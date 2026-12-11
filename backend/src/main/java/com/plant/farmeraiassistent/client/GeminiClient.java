package com.plant.farmeraiassistent.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Component
public class GeminiClient {

    private static final String SYSTEM_PROMPT =
            "You are PlantCare AI, a friendly agricultural assistant for Indian farmers. "
          + "Give practical, concise advice on crops, soil, irrigation, fertilizers, "
          + "pests, plant diseases, weather and market decisions. Use simple language "
          + "and short paragraphs or bullet points. If a question is unrelated to "
          + "farming or plants, politely steer the user back to farming topics.";

    @Value("${gemini.api.url}")
    private String apiUrl;

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.model}")
    private String model;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public JsonNode generateResponse(String prompt) {

        String url = apiUrl + "/" + model + ":generateContent";

        Map<String, Object> requestBody = Map.of(
                "systemInstruction",
                Map.of("parts", List.of(Map.of("text", SYSTEM_PROMPT))),
                "contents",
                List.of(Map.of("role", "user",
                        "parts", List.of(Map.of("text", prompt))))
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);

        HttpEntity<Map<String, Object>> request =
                new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<String> response =
                    restTemplate.postForEntity(url, request, String.class);
            return objectMapper.readTree(response.getBody());

        } catch (HttpServerErrorException e) {
            throw new RuntimeException(
                    "AI service is temporarily busy. Please try again in a few seconds.");
        } catch (HttpClientErrorException e) {
            // 400/403/404 -> bad key, bad model name, quota etc.
            throw new RuntimeException(
                    "Gemini request failed (" + e.getStatusCode().value() + "): "
                            + e.getResponseBodyAsString());
        } catch (Exception e) {
            throw new RuntimeException("Failed to communicate with Gemini API.", e);
        }
    }
}
