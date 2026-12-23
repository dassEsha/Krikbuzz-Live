package com.krikbuzz.backend.prediction;

import com.krikbuzz.backend.ball.BallDelivery;
import com.krikbuzz.backend.ball.BallRepository;
import com.krikbuzz.backend.match.CricketMatch;
import com.krikbuzz.backend.match.MatchRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PredictionService {

    private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private final PredictionRepository predictions;
    private final MatchRepository matches;
    private final BallRepository balls;

    public PredictionService(
            PredictionRepository p,
            MatchRepository m,
            BallRepository b
    ) {
        predictions = p;
        matches = m;
        balls = b;
    }

    public Prediction create(Long uid, String matchId, int innings, int over, String bucket) {
        CricketMatch m = matches.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("Match not found"));

        if (!BUCKETS.contains(bucket)) {
            throw new IllegalArgumentException("Bucket must be 0-5, 6-10 or 11+");
        }

        int target = m.getLegalBalls() == 0
                ? 1
                : (m.getLegalBalls() % 6 == 0 ? m.getLegalBalls() / 6 + 1 : m.getLegalBalls() / 6 + 2);

        if (innings != m.getInnings() || over != target) {
            throw new IllegalArgumentException("Predict only the next over: " + target);
        }

        if (predictions.existsByUserIdAndMatchIdAndInningsAndOverNumber(uid, matchId, innings, over)) {
            throw new IllegalArgumentException("You have already predicted this over");
        }

        return predictions.save(new Prediction(uid, matchId, innings, over, bucket));
    }

    @Transactional
    public void scoreOver(String matchId, int innings, int over) {
        int runs = balls.findByMatchIdAndInningsAndOverNumberOrderBySeqAsc(matchId, innings, over)
                .stream()
                .mapToInt(BallDelivery::getTotalRuns)
                .sum();

        String actual = runs <= 5 ? "0-5" : runs <= 10 ? "6-10" : "11+";

        for (Prediction p : predictions.findByMatchIdAndInningsAndOverNumber(matchId, innings, over)) {
            int points = p.getBucket().equals(actual)
                    ? 10
                    : adjacent(p.getBucket(), actual) ? 3 : 0;
            p.score(points);
            predictions.save(p);
        }
    }

    private boolean adjacent(String a, String b) {
        return Math.abs(BUCKETS.indexOf(a) - BUCKETS.indexOf(b)) == 1;
    }

    public List<Map<String, Object>> leaderboard(String matchId) {
        Map<Long, Integer> totals = new HashMap<>();
        for (Prediction p : predictions.findByMatchId(matchId)) {
            totals.merge(p.getUserId(), p.getPoints() == null ? 0 : p.getPoints(), Integer::sum);
        }

        return totals.entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .map(e -> Map.<String, Object>of("userId", e.getKey(), "points", e.getValue()))
                .toList();
    }
}
