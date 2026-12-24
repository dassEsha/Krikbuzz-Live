package com.krikbuzz.backend.simulator;

import com.krikbuzz.backend.ai.CommentaryService;
import com.krikbuzz.backend.entity.BallDelivery;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.MatchLock;
import com.krikbuzz.backend.service.PredictionService;
import com.krikbuzz.backend.websocket.BallWebSocketHandler;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class MatchSimulator {

    private static final int[] RUNS =
            {0, 0, 0, 1, 1, 1, 2, 3, 4, 4, 6};

    private final MatchRepository matches;
    private final BallRepository balls;
    private final BallWebSocketHandler ws;
    private final CommentaryService commentary;
    private final PredictionService predictions;
    private final TransactionTemplate tx;
    private final MatchLock lock;

    public MatchSimulator(
            MatchRepository m,
            BallRepository b,
            BallWebSocketHandler w,
            CommentaryService c,
            PredictionService p,
            TransactionTemplate tx,
            MatchLock lock
    ) {
        matches = m;
        balls = b;
        ws = w;
        commentary = c;
        predictions = p;
        this.tx = tx;
        this.lock = lock;
    }

    @Scheduled(fixedRate = 2500)
    public void tick() {
        if (matches.existsById("demo")) {
            deliver("demo");
        }
    }

    private record DeliveryResult(
            BallDelivery ball,
            boolean leaderboardChanged
    ) {}

    public BallDelivery deliver(String matchId) {

        synchronized (lock) {

            DeliveryResult result =
                    tx.execute(status -> bowl(matchId));

            BallDelivery ball = result.ball();

            ws.broadcast(matchId, ball.toMessage());

            commentary.generate(ball);

            if (result.leaderboardChanged()) {
                ws.broadcast(
                        matchId,
                        Map.of(
                                "type", "leaderboard",
                                "rows", predictions.leaderboard(matchId)
                        )
                );
            }

            return ball;
        }
    }

    private DeliveryResult bowl(String matchId) {

        CricketMatch m = matches.findById(matchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Match not found")
                );

        if (m.inningsOver()) {
            m.advance();
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();

        int chance = random.nextInt(100);

        String extraType =
                chance < 4 ? "wide" :
                        chance < 6 ? "noball" : null;

        boolean wicket =
                extraType == null && random.nextInt(100) < 5;

        int batRuns =
                wicket || "wide".equals(extraType)
                        ? 0
                        : RUNS[random.nextInt(RUNS.length)];

        long seq = balls.findTopByMatchIdOrderBySeqDesc(matchId)
                .map(BallDelivery::getSeq)
                .orElse(0L) + 1;

        BallDelivery ball = new BallDelivery(
                m, seq, batRuns, extraType, wicket
        );

        m.applyBall(
                batRuns,
                ball.getExtras(),
                wicket,
                ball.isLegal()
        );

        ball.recordScore(m);

        balls.saveAndFlush(ball);
        matches.save(m);

        boolean overDone =
                ball.isLegal() && m.getLegalBalls() % 6 == 0;

        boolean inningsDone = m.inningsOver();

        if (overDone || inningsDone) {
            predictions.scoreOver(
                    matchId,
                    ball.getGameNo(),
                    ball.getInnings(),
                    ball.getOverNumber()
            );
        }

        return new DeliveryResult(
                ball,
                overDone || inningsDone
        );
    }
}