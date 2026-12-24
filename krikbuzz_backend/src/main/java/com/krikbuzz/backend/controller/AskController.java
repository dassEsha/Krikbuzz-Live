package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.ai.AiService;
import com.krikbuzz.backend.ai.MatchStats;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import java.util.Map;
import java.util.NoSuchElementException;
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
        if (r.question() == null || r.question().isBlank() || r.question().length() > 300) {
            throw new IllegalArgumentException("Question must contain 1-300 characters");
        }
        CricketMatch m = matches.findById(matchId)
                .orElseThrow(() -> new NoSuchElementException("Match not found"));
        String context = m.getTeamA() + " vs " + m.getTeamB() + ". Current innings " + m.getInnings()
                + ", batting " + m.getBattingTeam()
                + (m.getTarget() > 0 ? ", target " + m.getTarget() : "") + ".\n"
                + "Innings 1 batting: " + m.getTeamA() + ". Innings 2 batting: " + m.getTeamB() + ".\n"
                + MatchStats.facts(balls.findByMatchIdAndGameNoOrderBySeqAsc(matchId, m.getGameNo()));
        return Map.of("answer", ai.answer(context, r.question()));
    }

    public record Request(String question) {
    }
}
