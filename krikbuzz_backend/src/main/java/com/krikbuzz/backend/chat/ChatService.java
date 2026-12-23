package com.krikbuzz.backend.chat;

import com.krikbuzz.backend.ai.AiService;
import java.time.Instant;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final ChatRepository repo;
    private final AiService ai;
    private final Map<Long, Deque<Instant>> rate = new ConcurrentHashMap<>();

    public ChatService(ChatRepository r, AiService a) {
        repo = r;
        ai = a;
    }

    public ChatMessage post(String matchId, Long userId, String text) {
        if (text == null || text.isBlank() || text.length() > 500) {
            throw new IllegalArgumentException("Message must contain 1-500 characters");
        }

        Deque<Instant> q = rate.computeIfAbsent(userId, k -> new ConcurrentLinkedDeque<>());
        Instant now = Instant.now();

        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst().isBefore(now.minusSeconds(10))) {
                q.pollFirst();
            }
            if (q.size() >= 5) {
                throw new IllegalArgumentException("Rate limit: maximum 5 messages per 10 seconds");
            }
        }

        if (ai.isAbusive(text)) {
            throw new ChatModerationException("Message blocked by chat moderation");
        }

        synchronized (q) {
            q.addLast(now);
        }

        return repo.save(new ChatMessage(matchId, userId, text.trim()));
    }

    public static class ChatModerationException extends RuntimeException {

        public ChatModerationException(String m) {
            super(m);
        }
    }
}
