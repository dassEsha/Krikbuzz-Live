package com.krikbuzz.backend.simulator;

import com.krikbuzz.backend.ai.CommentaryService;
import com.krikbuzz.backend.ball.BallDelivery;
import com.krikbuzz.backend.ball.BallRepository;
import com.krikbuzz.backend.match.CricketMatch;
import com.krikbuzz.backend.match.MatchRepository;
import com.krikbuzz.backend.prediction.PredictionService;
import com.krikbuzz.backend.websocket.BallWebSocketHandler;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatchSimulator {

    private final MatchRepository matches;
    private final BallRepository balls;
    private final BallWebSocketHandler ws;
    private final CommentaryService commentary;
    private final PredictionService predictions;

    public MatchSimulator(
            MatchRepository m,
            BallRepository b,
            BallWebSocketHandler w,
            CommentaryService c,
            PredictionService p
    ) {
        matches = m;
        balls = b;
        ws = w;
        commentary = c;
        predictions = p;
    }

    @Scheduled(fixedRate = 3000)
    public void tick() {
        if (matches.existsById("demo")) {
            deliver("demo");
        }
    }

    @Transactional
    public synchronized BallDelivery deliver(String matchId) {
        CricketMatch match = matches.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("Match not found"));

        long seq = balls.findTopByMatchIdOrderBySeqDesc(matchId)
                .map(BallDelivery::getSeq)
                .orElse(0L) + 1;

        int over = match.getLegalBalls() / 6 + 1;
        int ball = match.getLegalBalls() % 6 + 1;
        int[] outcomes = {0, 0, 1, 1, 2, 3, 4, 4, 6};
        int r = outcomes[ThreadLocalRandom.current().nextInt(outcomes.length)];
        boolean wicket = ThreadLocalRandom.current().nextInt(100) < 5;
        boolean legal = true;
        int extras = 0;

        BallDelivery d = balls.save(new BallDelivery(
                matchId,
                seq,
                match.getInnings(),
                over,
                ball,
                r,
                extras,
                wicket,
                legal,
                wicket ? "bowled" : null
        ));

        match.applyBall(r, wicket, legal);
        matches.save(match);

        ws.broadcast(d);
        commentary.generate(d);

        if (match.getLegalBalls() % 6 == 0) {
            predictions.scoreOver(matchId, match.getInnings(), over);
        }

        return d;
    }
}
