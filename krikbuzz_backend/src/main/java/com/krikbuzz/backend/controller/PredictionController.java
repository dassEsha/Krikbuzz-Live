package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.entity.Prediction;
import com.krikbuzz.backend.service.PredictionService;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{matchId}")
public class PredictionController {

    private final PredictionService service;

    public PredictionController(PredictionService s) {
        service = s;
    }

    @PostMapping("/predictions")
    public Map<String, Object> predict(@PathVariable String matchId, @RequestBody Request r) {
        Prediction p = service.create(userId(), matchId, r.innings(), r.over(), r.bucket());
        return Map.of(
                "id", p.getId(),
                "innings", p.getInnings(),
                "over", p.getOverNumber(),
                "bucket", p.getBucket()
        );
    }

    @GetMapping("/leaderboard")
    public List<Map<String, Object>> leaderboard(@PathVariable String matchId) {
        return service.leaderboard(matchId);
    }

    private Long userId() {
        return (Long) SecurityContextHolder.getContext().getAuthentication().getDetails();
    }

    public record Request(int innings, int over, String bucket) {
    }
}
