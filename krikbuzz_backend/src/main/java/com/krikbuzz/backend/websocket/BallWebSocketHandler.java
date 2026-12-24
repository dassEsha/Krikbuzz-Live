package com.krikbuzz.backend.websocket;

import com.krikbuzz.backend.entity.BallDelivery;
import com.krikbuzz.backend.repository.BallRepository;
import tools.jackson.databind.ObjectMapper;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class BallWebSocketHandler extends TextWebSocketHandler {

    private static final String LAST_SEQ = "lastSeq";

    private final BallRepository balls;
    private final ObjectMapper mapper;

    private final Map<String, Map<String, WebSocketSession>> rooms =
            new ConcurrentHashMap<>();

    public BallWebSocketHandler(BallRepository balls, ObjectMapper mapper) {
        this.balls = balls;
        this.mapper = mapper;
    }

    @Override
    public synchronized void afterConnectionEstablished(WebSocketSession raw) {
        try {
            var query = UriComponentsBuilder.fromUri(raw.getUri())
                    .build()
                    .getQueryParams();

            String matchId = Optional.ofNullable(query.getFirst("matchId"))
                    .filter(v -> !v.isBlank())
                    .orElse("demo");

            long since = Long.parseLong(
                    Optional.ofNullable(query.getFirst("since")).orElse("0")
            );

            if (since < 0) {
                raw.close(CloseStatus.BAD_DATA);
                return;
            }

            WebSocketSession session =
                    new ConcurrentWebSocketSessionDecorator(
                            raw, 5000, 2 * 1024 * 1024
                    );

            session.getAttributes().put(LAST_SEQ, since);

            // Replay missed deliveries before registering the connection.
            for (BallDelivery ball :
                    balls.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since)) {
                send(session, ball.toMessage());
            }

            if (session.isOpen()) {
                rooms.computeIfAbsent(matchId, key -> new ConcurrentHashMap<>())
                        .put(raw.getId(), session);
            }

        } catch (NumberFormatException e) {
            closeQuietly(raw, CloseStatus.BAD_DATA);
        } catch (Exception e) {
            removeSession(raw.getId());
            closeQuietly(raw, CloseStatus.SERVER_ERROR);
        }
    }

    public synchronized void broadcast(
            String matchId,
            Map<String, Object> message
    ) {
        Map<String, WebSocketSession> room = rooms.get(matchId);

        if (room == null || room.isEmpty()) {
            return;
        }

        for (Map.Entry<String, WebSocketSession> entry : room.entrySet()) {
            WebSocketSession session = entry.getValue();

            try {
                if (!session.isOpen()) {
                    room.remove(entry.getKey(), session);
                    continue;
                }

                send(session, message);

            } catch (Exception e) {
                room.remove(entry.getKey(), session);
                closeQuietly(session, CloseStatus.SERVER_ERROR);
            }
        }

        if (room.isEmpty()) {
            rooms.remove(matchId, room);
        }
    }

    private void send(
            WebSocketSession session,
            Map<String, Object> message
    ) throws Exception {

        if ("ball".equals(message.get("type"))) {
            Object value = message.get("seq");

            if (!(value instanceof Number number)) {
                return;
            }

            long seq = number.longValue();

            Object previous = session.getAttributes().get(LAST_SEQ);
            long lastSeq = previous instanceof Number n
                    ? n.longValue()
                    : 0L;

            if (seq <= lastSeq) {
                return;
            }

            session.sendMessage(
                    new TextMessage(mapper.writeValueAsString(message))
            );

            session.getAttributes().put(LAST_SEQ, seq);
            return;
        }

        session.sendMessage(
                new TextMessage(mapper.writeValueAsString(message))
        );
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status
    ) {
        removeSession(session.getId());
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception
    ) {
        removeSession(session.getId());
        closeQuietly(session, CloseStatus.SERVER_ERROR);
    }

    private void removeSession(String sessionId) {
        rooms.forEach((matchId, room) -> {
            room.remove(sessionId);

            if (room.isEmpty()) {
                rooms.remove(matchId, room);
            }
        });
    }

    private void closeQuietly(
            WebSocketSession session,
            CloseStatus status
    ) {
        try {
            if (session != null && session.isOpen()) {
                session.close(status);
            }
        } catch (Exception ignored) {
            // The peer may already have disconnected.
        }
    }
}