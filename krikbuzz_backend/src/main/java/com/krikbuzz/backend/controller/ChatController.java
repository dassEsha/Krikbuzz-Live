package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.entity.ChatMessage;
import com.krikbuzz.backend.service.ChatService;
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
@RequestMapping("/api/matches/{matchId}/chat")
public class ChatController {

    private final ChatService service;

    public ChatController(ChatService s) {
        service = s;
    }

    @GetMapping
    public List<Map<String, Object>> history(@PathVariable String matchId) {
        return service.history(matchId);
    }

    @PostMapping
    public Map<String, Object> post(@PathVariable String matchId, @RequestBody Request r) {
        Long userId = (Long) SecurityContextHolder.getContext().getAuthentication().getDetails();
        ChatMessage m = service.post(matchId, userId, r.text());
        return Map.of(
                "id", m.getId(),
                "userId", m.getUserId(),
                "text", m.getText(),
                "createdAt", m.getCreatedAt().toString()
        );
    }

    public record Request(String text) {
    }
}
