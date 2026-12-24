package com.krikbuzz.backend.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;

class AiServiceTest {

    @SuppressWarnings("unchecked")
    private ObjectProvider<ChatClient.Builder> emptyProvider() {
        ObjectProvider<ChatClient.Builder> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        return provider;
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<ChatClient.Builder> providerReturning(String content) {
        ObjectProvider<ChatClient.Builder> provider = mock(ObjectProvider.class);
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient client = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec request = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec response = mock(ChatClient.CallResponseSpec.class);

        when(provider.getIfAvailable()).thenReturn(builder);
        when(builder.build()).thenReturn(client);
        when(client.prompt()).thenReturn(request);
        when(request.user(anyString())).thenReturn(request);
        when(request.call()).thenReturn(response);
        when(response.content()).thenReturn(content);
        return provider;
    }

    @Test
    void extractsIntegerAndDecimalNumbers() {
        Set<String> extracted = AiService.numbers("Score 145/3 in 16.4 overs, RR 8.70.");
        assertEquals(Set.of("145", "3", "16.4", "8.70"), extracted);
    }

    @Test
    void fallsBackGracefullyWhenModelReturnsNullOrBlank() {
        AiService nullAi = new AiService(providerReturning(null));
        AiService blankAi = new AiService(providerReturning("   "));

        assertTrue(nullAi.isAbusive("you idiot"));
        assertFalse(nullAi.isAbusive("great shot"));
        assertEquals("A new delivery has been recorded.", nullAi.commentary("over 1.1"));
        assertEquals("I couldn't retrieve an answer right now.", nullAi.answer("Score 10/0", "score?"));

        assertTrue(blankAi.isAbusive("you idiot"));
        assertEquals("A new delivery has been recorded.", blankAi.commentary("over 1.1"));
        assertEquals("I couldn't retrieve an answer right now.", blankAi.answer("Score 10/0", "score?"));
    }

    @Test
    void fallsBackWhenNoChatClientAvailable() {
        AiService ai = new AiService(emptyProvider());

        assertTrue(ai.isAbusive("What an idiot!"));
        assertFalse(ai.isAbusive("What a boundary!"));
        assertEquals("A new delivery has been recorded.", ai.commentary("runs 4"));
        assertEquals("I couldn't retrieve an answer right now.", ai.answer("runs 4", "score?"));
    }

    @Test
    void allowsGroundedNumbersAndRefusesInventedNumbers() {
        String context = "Top scorer: A. Rao with 42 runs in 28 balls.";

        AiService groundedAi = new AiService(providerReturning("A. Rao scored 42 runs off 28 balls."));
        assertEquals(
                "A. Rao scored 42 runs off 28 balls.",
                groundedAi.answer(context, "Who is the top scorer?")
        );

        AiService hallucinatingAi = new AiService(providerReturning("A. Rao scored 55 runs off 28 balls."));
        assertEquals(
                "I can't answer that from the match data.",
                hallucinatingAi.answer(context, "Who is the top scorer?")
        );
    }
}
