package com.krikbuzz.backend.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class AiService {

    private final ObjectProvider<ChatClient.Builder> builders;

    public AiService(ObjectProvider<ChatClient.Builder> builders) {
        this.builders = builders;
    }

    private String ask(String prompt, String fallback) {
        try {
            ChatClient.Builder builder = builders.getIfAvailable();
            if (builder == null) {
                return fallback;
            }
            String content = builder.build()
                    .prompt()
                    .user(prompt)
                    .call()
                    .content();
            return content != null && !content.isBlank() ? content : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    public boolean isAbusive(String text) {
        boolean fallback = text.toLowerCase()
                .matches(".*\\b(fuck|shit|bitch|bastard|idiot)\\b.*");

        String answer = ask(
                "Classify this cricket fan chat message for abusive, hateful or threatening content. "
                        + "Reply only BLOCK or ALLOW. Message: "
                        + text,
                fallback ? "BLOCK" : "ALLOW"
        );

        return answer.trim().toUpperCase().startsWith("BLOCK");
    }

    public String commentary(String ballFacts) {
        return ask(
                "Write one short, factual cricket commentary line using only these facts: "
                        + ballFacts,
                "A new delivery has been recorded."
        );
    }

    public String answer(String context, String question) {
        return ask(
                "Answer the fan question using ONLY the match data below. "
                        + "Do not invent scores or statistics. If the answer is unavailable, "
                        + "say that the information is not available.\n\n"
                        + "Match data: "
                        + context
                        + "\nQuestion: "
                        + question,
                "I couldn't retrieve an answer right now."
        );
    }
}
