package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.entity.BallDelivery;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.websocket.BallWebSocketHandler;
import java.util.Map;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class CommentaryService {
    private final AiService ai;
    private final BallRepository balls;
    private final BallWebSocketHandler ws;

    public CommentaryService(AiService ai, BallRepository balls, BallWebSocketHandler ws) {
        this.ai = ai;
        this.balls = balls;
        this.ws = ws;
    }

    @Async
    public void generate(BallDelivery ball) {
        String facts = "over " + ball.getOverNumber() + "." + ball.getBallInOver()
                + ", bowler " + ball.getBowler() + ", batter " + ball.getBatter()
                + ", runs off the bat " + ball.getBatsmanRuns() + ", extra "
                + (ball.getExtraType() == null ? "none" : ball.getExtraType())
                + ", wicket " + (ball.isWicket() ? "yes, bowled" : "no");
        String line = ai.commentary(facts);
        balls.findById(ball.getId()).ifPresent(saved -> {
            saved.setCommentary(line);
            balls.save(saved);
            // "ballSeq", not "seq", so it is never mistaken for a delivery
            ws.broadcast(saved.getMatchId(), Map.of("type", "commentary", "ballSeq", saved.getSeq(), "text", line));
        });
    }
}
