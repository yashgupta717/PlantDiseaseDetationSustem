package com.plant.farmeraiassistent.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Component
public class WeatherClient {

    @Value("${weather.api.forecast.url}")
    private String forecastUrl;

    @Value("${weather.api.url}")
    private String currentWeatherUrl;

    @Value("${weather.api.key}")
    private String apiKey;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public WeatherClient() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    public JsonNode getCurrentWeather(String city) {
        URI uri = UriComponentsBuilder.fromUriString(currentWeatherUrl)
                .queryParam("key", apiKey)
                .queryParam("q", city + ",India")
                .queryParam("aqi", "no")
                .build().encode().toUri();
        return call(uri);
    }

    public JsonNode getForecast(String city, int days) {
        URI uri = UriComponentsBuilder.fromUriString(forecastUrl)
                .queryParam("key", apiKey)
                .queryParam("q", city + ",India")
                .queryParam("days", days)
                .queryParam("aqi", "no")
                .queryParam("alerts", "no")
                .build().encode().toUri();
        return call(uri);
    }

    private JsonNode call(URI uri) {
        try {
            String response = restTemplate.getForObject(uri, String.class);
            return objectMapper.readTree(response);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == 400) {
                throw new IllegalArgumentException("City not found. Please check the name.");
            }
            throw new RuntimeException("Weather service error: " + e.getStatusCode().value(), e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch weather data", e);
        }
    }
}
