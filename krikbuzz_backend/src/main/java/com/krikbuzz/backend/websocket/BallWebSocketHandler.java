package com.krikbuzz.backend.websocket;

import com.krikbuzz.backend.ball.BallDelivery;
import com.krikbuzz.backend.ball.BallRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

@Component
public class BallWebSocketHandler extends TextWebSocketHandler {

    private final BallRepository balls;
    private final ObjectMapper mapper;
    private final Map<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final Map<String, Object> locks = new ConcurrentHashMap<>();

    public BallWebSocketHandler(BallRepository b, ObjectMapper m) {
        balls = b;
        mapper = m;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession s) throws Exception {
        String matchId = query(s, "matchId", "demo");
        long since = Long.parseLong(query(s, "since", "0"));
        Object lock = locks.computeIfAbsent(matchId, k -> new Object());

        synchronized (lock) {
            sessions.computeIfAbsent(matchId, k -> ConcurrentHashMap.newKeySet()).add(s);
            long high = balls.findTopByMatchIdOrderBySeqDesc(matchId)
                    .map(BallDelivery::getSeq)
                    .orElse(0L);
            List<BallDelivery> missed = balls
                    .findByMatchIdAndSeqGreaterThanAndSeqLessThanEqualOrderBySeqAsc(matchId, since, high);
            for (BallDelivery b : missed) {
                send(s, Map.of("type", "ball", "ball", BallView.of(b)));
            }
        }
    }

    public void broadcast(BallDelivery b) {
        Object lock = locks.computeIfAbsent(b.getMatchId(), k -> new Object());

        synchronized (lock) {
            for (WebSocketSession s : sessions.getOrDefault(b.getMatchId(), Set.of())) {
                if (s.isOpen()) {
                    try {
                        send(s, Map.of("type", "ball", "ball", BallView.of(b)));
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
        sessions.values().forEach(set -> set.remove(s));
    }

    private void send(WebSocketSession s, Object value) throws Exception {
        s.sendMessage(new TextMessage(mapper.writeValueAsString(value)));
    }

    private String query(WebSocketSession s, String key, String fallback) {
        if (s.getUri() == null) {
            return fallback;
        }
        String q = s.getUri().getQuery();
        if (q != null) {
            for (String p : q.split("&")) {
                String[] a = p.split("=", 2);
                if (a.length == 2 && a[0].equals(key)) {
                    return a[1];
                }
            }
        }
        return fallback;
    }

    public record BallView(
            long seq,
            int innings,
            int overNumber,
            int ballInOver,
            int batsmanRuns,
            int extras,
            int totalRuns,
            boolean wicket,
            boolean legal,
            String dismissal,
            String commentary
    ) {

        static BallView of(BallDelivery b) {
            return new BallView(
                    b.getSeq(),
                    b.getInnings(),
                    b.getOverNumber(),
                    b.getBallInOver(),
                    b.getBatsmanRuns(),
                    b.getExtras(),
                    b.getTotalRuns(),
                    b.isWicket(),
                    b.isLegal(),
                    b.getDismissal(),
                    b.getCommentary()
            );
        }
    }
}
