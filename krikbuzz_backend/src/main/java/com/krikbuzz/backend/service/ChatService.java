package com.krikbuzz.backend.service;

import com.krikbuzz.backend.ai.AiService;
import com.krikbuzz.backend.entity.AppUser;
import com.krikbuzz.backend.entity.ChatMessage;
import com.krikbuzz.backend.repository.ChatRepository;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.websocket.BallWebSocketHandler;
import org.springframework.stereotype.Service;

@Service
public class ChatService {
    private final ChatRepository repo;
    private final AiService ai;
    private final UserRepository users;
    private final BallWebSocketHandler ws;
    private final Map<Long, Deque<Instant>> rate = new ConcurrentHashMap<>();

    public ChatService(ChatRepository repo, AiService ai, UserRepository users, BallWebSocketHandler ws) {
        this.repo = repo;
        this.ai = ai;
        this.users = users;
        this.ws = ws;
    }

    public ChatMessage post(String matchId, Long userId, String text) {
        if (text == null || text.isBlank() || text.length() > 500) {
            throw new IllegalArgumentException("Message must contain 1-500 characters");
        }
        Deque<Instant> q = rate.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (q) {
            Instant now = Instant.now();
            while (!q.isEmpty() && q.peekFirst().isBefore(now.minusSeconds(10))) q.pollFirst();
            if (q.size() >= 5) throw new IllegalArgumentException("Rate limit: maximum 5 messages per 10 seconds");
            q.addLast(now); // reserve the slot now, so parallel requests cannot all get through
        }
        if (ai.isAbusive(text)) throw new ChatModerationException("Message blocked by chat moderation");
        ChatMessage saved = repo.save(new ChatMessage(matchId, userId, text.trim()));
        Map<String, Object> message = new LinkedHashMap<>(view(saved));
        message.put("type", "chat");
        ws.broadcast(matchId, message);
        return saved;
    }

    public List<Map<String, Object>> history(String matchId) {
        List<ChatMessage> latest = new ArrayList<>(repo.findTop50ByMatchIdOrderByIdDesc(matchId));
        Collections.reverse(latest);
        return latest.stream().map(this::view).toList();
    }

    private Map<String, Object> view(ChatMessage m) {
        return Map.of(
                "id", m.getId(),
                "userId", m.getUserId(),
                "name", users.findById(m.getUserId()).map(AppUser::getName).orElse("Fan"),
                "text", m.getText(),
                "createdAt", m.getCreatedAt().toString());
    }

    public static class ChatModerationException extends RuntimeException {
        public ChatModerationException(String message) { super(message); }
    }
}
