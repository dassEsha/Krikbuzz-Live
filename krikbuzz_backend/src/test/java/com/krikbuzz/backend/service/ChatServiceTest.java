package com.krikbuzz.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.krikbuzz.backend.ai.AiService;
import com.krikbuzz.backend.entity.AppUser;
import com.krikbuzz.backend.entity.ChatMessage;
import com.krikbuzz.backend.entity.Role;
import com.krikbuzz.backend.repository.ChatRepository;
import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.websocket.BallWebSocketHandler;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ChatServiceTest {

    private ChatRepository repo;
    private AiService ai;
    private UserRepository users;
    private BallWebSocketHandler ws;
    private ChatService service;

    @BeforeEach
    void setUp() {
        repo = mock(ChatRepository.class);
        ai = mock(AiService.class);
        users = mock(UserRepository.class);
        ws = mock(BallWebSocketHandler.class);
        service = new ChatService(repo, ai, users, ws);

        when(users.findById(1L)).thenReturn(Optional.of(new AppUser("fan@t.com", "pw", "Riya", Role.FAN)));
        when(repo.save(any(ChatMessage.class))).thenAnswer(inv -> {
            ChatMessage m = inv.getArgument(0);
            Field id = ChatMessage.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(m, 42L);
            return m;
        });
    }

    @Test
    void rejectsBlankOrOversizedMessages() {
        assertThrows(IllegalArgumentException.class, () -> service.post("demo", 1L, "   "));
        assertThrows(IllegalArgumentException.class, () -> service.post("demo", 1L, "a".repeat(501)));
    }

    @Test
    void blocksAbusiveMessageWithModerationException() {
        when(ai.isAbusive("bad words")).thenReturn(true);
        assertThrows(
                ChatService.ChatModerationException.class,
                () -> service.post("demo", 1L, "bad words")
        );
    }

    @Test
    void savesAndBroadcastsValidMessage() {
        when(ai.isAbusive("Great cover drive!")).thenReturn(false);

        ChatMessage saved = service.post("demo", 1L, "  Great cover drive!  ");
        assertEquals("Great cover drive!", saved.getText());
        assertEquals(42L, saved.getId());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(ws).broadcast(eq("demo"), captor.capture());
        assertEquals("chat", captor.getValue().get("type"));
        assertEquals("Riya", captor.getValue().get("name"));
        assertEquals("Great cover drive!", captor.getValue().get("text"));
    }

    @Test
    void enforcesRateLimitOfFiveMessagesPerTenSeconds() {
        when(ai.isAbusive(any())).thenReturn(false);
        for (int i = 0; i < 5; i++) {
            service.post("demo", 1L, "msg " + i);
        }

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.post("demo", 1L, "msg 6")
        );
        assertTrue(ex.getMessage().contains("Rate limit"));
    }

    @Test
    void returnsChatHistoryInChronologicalOrder() throws Exception {
        ChatMessage newer = new ChatMessage("demo", 1L, "second");
        ChatMessage older = new ChatMessage("demo", 1L, "first");
        Field id = ChatMessage.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(newer, 2L);
        id.set(older, 1L);

        when(repo.findTop50ByMatchIdOrderByIdDesc("demo")).thenReturn(List.of(newer, older));

        List<Map<String, Object>> history = service.history("demo");
        assertEquals(2, history.size());
        assertEquals("first", history.get(0).get("text"));
        assertEquals("second", history.get(1).get("text"));
    }
}
