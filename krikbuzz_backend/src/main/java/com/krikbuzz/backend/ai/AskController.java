package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.ball.BallDelivery;
import com.krikbuzz.backend.ball.BallRepository;
import com.krikbuzz.backend.match.CricketMatch;
import com.krikbuzz.backend.match.MatchRepository;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{matchId}/ask")
public class AskController {

    private final MatchRepository matches;
    private final BallRepository balls;
    private final AiService ai;

    public AskController(MatchRepository m, BallRepository b, AiService a) {
        matches = m;
        balls = b;
        ai = a;
    }

    @PostMapping
    public Map<String, String> ask(@PathVariable String matchId, @RequestBody Request r) {
        CricketMatch m = matches.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("Match not found"));

        long latestSeq = balls.findTopByMatchIdOrderBySeqDesc(matchId)
                .map(BallDelivery::getSeq)
                .orElse(0L);
        long sinceSeq = Math.max(0L, latestSeq - 12L);

        List<String> recentDeliveries = balls
                .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, sinceSeq)
                .stream()
                .map(b -> "seq " + b.getSeq() + " runs " + b.getTotalRuns() + " wicket " + b.isWicket())
                .toList();

        String context = "Teams " + m.getTeamA() + " vs " + m.getTeamB()
                + ". Innings " + m.getInnings()
                + ". Batting " + m.getBattingTeam()
                + ". Score " + m.getRuns() + "/" + m.getWickets()
                + ". Legal balls " + m.getLegalBalls()
                + ". Overs " + m.getCurrentOver()
                + ". Recent deliveries: " + recentDeliveries;

        return Map.of("answer", ai.answer(context, r.question()));
    }

    public record Request(String question) {
    }
}
