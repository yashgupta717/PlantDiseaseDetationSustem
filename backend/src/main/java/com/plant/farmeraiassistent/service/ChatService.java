package com.plant.farmeraiassistent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.plant.farmeraiassistent.client.GeminiClient;
import com.plant.farmeraiassistent.dto.ChatResponse;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final GeminiClient geminiClient;

    public ChatService(GeminiClient geminiClient) {
        this.geminiClient = geminiClient;
    }

    public ChatResponse chat(String message) {

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Message cannot be empty."
            );
        }

        JsonNode response =
                geminiClient.generateResponse(message);

        ChatResponse chatResponse =
                new ChatResponse();

        chatResponse.setResponse(
                extractText(response)
        );

        return chatResponse;
    }

    private String extractText(JsonNode response) {

        JsonNode candidates = response.path("candidates");

        if (candidates.isArray() && !candidates.isEmpty()) {

            JsonNode parts = candidates.get(0)
                    .path("content")
                    .path("parts");

            StringBuilder sb = new StringBuilder();

            if (parts.isArray()) {
                for (JsonNode part : parts) {
                    // skip "thought" parts some models return
                    if (part.path("thought").asBoolean(false)) continue;
                    if (part.hasNonNull("text")) {
                        sb.append(part.get("text").asText());
                    }
                }
            }

            if (!sb.isEmpty()) {
                return sb.toString().trim();
            }
        }

        if (response.path("promptFeedback").hasNonNull("blockReason")) {
            return "Sorry, I can't answer that question. Please try rephrasing it.";
        }

        return "No response received from AI.";
    }
}
