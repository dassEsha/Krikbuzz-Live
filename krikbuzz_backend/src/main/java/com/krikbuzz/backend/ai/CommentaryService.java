package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.ball.BallDelivery;
import com.krikbuzz.backend.ball.BallRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class CommentaryService {

    private final AiService ai;
    private final BallRepository balls;

    public CommentaryService(AiService a, BallRepository b) {
        ai = a;
        balls = b;
    }

    @Async
    public void generate(BallDelivery ball) {
        String facts = "innings " + ball.getInnings()
                + ", over " + ball.getOverNumber() + "." + ball.getBallInOver()
                + ", runs " + ball.getTotalRuns()
                + ", wicket " + ball.isWicket();

        String line = ai.commentary(facts);

        balls.findById(ball.getId()).ifPresent(saved -> {
            saved.setCommentary(line);
            balls.save(saved);
        });
    }
}
