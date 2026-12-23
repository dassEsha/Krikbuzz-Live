package com.krikbuzz.backend.match;

import com.krikbuzz.backend.ball.BallRepository;
import com.krikbuzz.backend.simulator.MatchSimulator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchRepository matches;
    private final BallRepository balls;
    private final MatchSimulator simulator;

    public MatchController(MatchRepository m, BallRepository b, MatchSimulator s) {
        matches = m;
        balls = b;
        simulator = s;
    }

    @GetMapping
    public List<Map<String, Object>> all() {
        return matches.findAll().stream()
                .map(this::view)
                .toList();
    }

    @GetMapping("/{id}/balls")
    public Map<String, Object> getBalls(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") long since
    ) {
        if (!matches.existsById(id)) {
            throw new NoSuchElementException("Match not found");
        }

        List<Map<String, Object>> list = balls
                .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(id, since)
                .stream()
                .map(b -> Map.<String, Object>of(
                        "seq", b.getSeq(),
                        "innings", b.getInnings(),
                        "over", b.getOverNumber(),
                        "ball", b.getBallInOver(),
                        "runs", b.getTotalRuns(),
                        "wicket", b.isWicket(),
                        "legal", b.isLegal(),
                        "commentary", b.getCommentary() == null ? "" : b.getCommentary()
                ))
                .toList();

        return Map.of("balls", list);
    }

    @PostMapping("/{id}/simulate")
    public Map<String, Object> simulate(@PathVariable String id) {
        return Map.of("ball", simulator.deliver(id));
    }

    private Map<String, Object> view(CricketMatch m) {
        double overs = m.getLegalBalls() / 6 + (m.getLegalBalls() % 6) / 10.0;
        double rr = m.getLegalBalls() == 0 ? 0 : (double) m.getRuns() * 6 / m.getLegalBalls();

        return Map.of(
                "id", m.getId(),
                "teamA", m.getTeamA(),
                "teamB", m.getTeamB(),
                "status", m.getStatus(),
                "innings", m.getInnings(),
                "battingTeam", m.getBattingTeam(),
                "runs", m.getRuns(),
                "wickets", m.getWickets(),
                "overs", overs,
                "runRate", Math.round(rr * 100.0) / 100.0
        );
    }
}
