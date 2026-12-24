package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.service.LiveCricketService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/live-matches")
public class LiveMatchController {

    private final LiveCricketService liveCricketService;

    public LiveMatchController(LiveCricketService liveCricketService) {
        this.liveCricketService = liveCricketService;
    }

    @GetMapping
    public Map<String, Object> all() {
        return liveCricketService.toResponse(liveCricketService.current());
    }

    @PostMapping("/refresh")
    public Map<String, Object> refresh() {
        return liveCricketService.toResponse(liveCricketService.refresh());
    }
}
