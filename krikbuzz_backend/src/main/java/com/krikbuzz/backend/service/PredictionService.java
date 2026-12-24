package com.krikbuzz.backend.service;

import com.krikbuzz.backend.entity.AppUser;
import com.krikbuzz.backend.entity.BallDelivery;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.entity.Prediction;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.repository.PredictionRepository;
import com.krikbuzz.backend.repository.UserRepository;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class PredictionService {
    private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private final PredictionRepository predictions;
    private final MatchRepository matches;
    private final BallRepository balls;
    private final UserRepository users;
    private final MatchLock lock;

    public PredictionService(PredictionRepository p, MatchRepository m, BallRepository b,
                             UserRepository u, MatchLock lock) {
        predictions = p;
        matches = m;
        balls = b;
        users = u;
        this.lock = lock;
    }

    public Prediction create(Long uid, String matchId, int innings, int over, String bucket) {
        if (bucket == null || !BUCKETS.contains(bucket)) {
            throw new IllegalArgumentException("Bucket must be 0-5, 6-10 or 11+");
        }
        synchronized (lock) {
            CricketMatch m = matches.findById(matchId)
                    .orElseThrow(() -> new IllegalArgumentException("Match not found"));
            int target = m.getLegalBalls() / 6 + 1;
            // An over has started as soon as any ball, including a wide, is bowled in it.
            if (balls.existsByMatchIdAndGameNoAndInningsAndOverNumber(matchId, m.getGameNo(), m.getInnings(), target)) {
                target++;
            }
            if (m.inningsOver() || target > CricketMatch.MAX_LEGAL_BALLS / 6) {
                throw new IllegalArgumentException("Predictions are closed for this innings");
            }
            if (innings != m.getInnings() || over != target) {
                throw new IllegalArgumentException("Predict only the next over: " + target);
            }
            if (predictions.existsByUserIdAndMatchIdAndGameNoAndInningsAndOverNumber(
                    uid, matchId, m.getGameNo(), innings, over)) {
                throw new IllegalArgumentException("You have already predicted this over");
            }
            return predictions.save(new Prediction(uid, matchId, m.getGameNo(), innings, over, bucket));
        }
    }

    public void scoreOver(String matchId, int gameNo, int innings, int over) {
        int runs = balls.findByMatchIdAndGameNoAndInningsAndOverNumber(matchId, gameNo, innings, over)
                .stream().mapToInt(BallDelivery::getTotalRuns).sum();
        String actual = runs <= 5 ? "0-5" : runs <= 10 ? "6-10" : "11+";
        for (Prediction p : predictions.findByMatchIdAndGameNoAndInningsAndOverNumber(matchId, gameNo, innings, over)) {
            int gap = Math.abs(BUCKETS.indexOf(p.getBucket()) - BUCKETS.indexOf(actual));
            p.score(gap == 0 ? 10 : gap == 1 ? 3 : 0);
            predictions.save(p);
        }
    }

    public List<Map<String, Object>> leaderboard(String matchId) {
        Map<Long, Integer> totals = new HashMap<>();
        for (Prediction p : predictions.findByMatchId(matchId)) {
            totals.merge(p.getUserId(), p.getPoints() == null ? 0 : p.getPoints(), Integer::sum);
        }
        return totals.entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .limit(20)
                .map(e -> Map.<String, Object>of(
                        "userId", e.getKey(),
                        "name", users.findById(e.getKey()).map(AppUser::getName).orElse("Fan"),
                        "points", e.getValue()))
                .toList();
    }
}
