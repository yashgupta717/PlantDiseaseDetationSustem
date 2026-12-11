package com.plant.farmeraiassistent.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Daily mandi prices from the official data.gov.in (Agmarknet) API.
 * Resource: "Current Daily Price of Various Commodities from Various Markets (Mandi)"
 */
@Component
public class MarketClient {

    private static final int PAGE_SIZE = 500;
    private static final int MAX_PAGES = 10;

    @Value("${market.api.url}")
    private String apiUrl;

    @Value("${market.api.key:}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** All records (several pages if needed). Throws a readable RuntimeException on failure. */
    public List<JsonNode> getRecords() {

        if (apiKey == null || apiKey.isBlank()) {
            throw new RuntimeException(
                    "Market API key is missing. Get a free key at data.gov.in "
                            + "(Register -> My Account -> API key) and put it in "
                            + "application.properties as market.api.key=YOUR_KEY "
                            + "(or set the MARKET_API_KEY environment variable).");
        }

        List<JsonNode> all = new ArrayList<>();
        int offset = 0;

        for (int page = 0; page < MAX_PAGES; page++) {

            JsonNode body = fetchPage(offset);
            JsonNode records = body.path("records");

            if (!records.isArray() || records.isEmpty()) {
                break;
            }

            records.forEach(all::add);
            offset += records.size();

            int total = body.path("total").asInt(0);
            if (total > 0 && offset >= total) {
                break;
            }
        }

        if (all.isEmpty()) {
            throw new RuntimeException(
                    "data.gov.in returned no price records right now. Try again later.");
        }
        return all;
    }

    private JsonNode fetchPage(int offset) {

        URI uri = UriComponentsBuilder.fromUriString(apiUrl)
                .queryParam("api-key", apiKey.trim())
                .queryParam("format", "json")
                .queryParam("limit", PAGE_SIZE)
                .queryParam("offset", offset)
                .build().encode().toUri();

        // Browser-like headers: data.gov.in sometimes rejects bare Java clients
        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "Mozilla/5.0 (PlantCareAI)");
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        try {
            String json = restTemplate.exchange(
                    uri, HttpMethod.GET, new HttpEntity<>(headers), String.class)
                    .getBody();
            return objectMapper.readTree(json);

        } catch (HttpStatusCodeException e) {
            int code = e.getStatusCode().value();
            String hint = (code == 401 || code == 403)
                    ? " (API key invalid, or request blocked by data.gov.in)"
                    : "";
            throw new RuntimeException("data.gov.in error " + code + hint);

        } catch (ResourceAccessException e) {
            throw new RuntimeException(
                    "Cannot reach data.gov.in (internet problem or the site is down).");

        } catch (Exception e) {
            throw new RuntimeException(
                    "Unexpected response from data.gov.in (maybe not JSON).");
        }
    }
}
