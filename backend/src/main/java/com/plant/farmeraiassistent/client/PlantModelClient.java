
package com.plant.farmeraiassistent.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Sends the leaf photo to our own CNN model running in FastAPI.
 */
@Component
public class PlantModelClient {

    @Value("${plant.model.url}")
    private String modelUrl;

    @Value("${plant.model.field}")
    private String fieldName;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Existing disease prediction
    public JsonNode predict(MultipartFile image) throws IOException {
        return sendImage(image, modelUrl);
    }

    // New prediction stability feature
    public JsonNode predictStability(MultipartFile image) throws IOException {

        String baseUrl = modelUrl.endsWith("/")
                ? modelUrl.substring(0, modelUrl.length() - 1)
                : modelUrl;

        if (baseUrl.endsWith("/predict")) {
            baseUrl = baseUrl.substring(
                    0, baseUrl.length() - "/predict".length()
            );
        }

        String stabilityUrl = baseUrl + "/predict-stability";

        return sendImage(image, stabilityUrl);
    }

    // Shared method for sending images to FastAPI
    private JsonNode sendImage(MultipartFile image, String url)
            throws IOException {

        String filename = image.getOriginalFilename() != null
                ? image.getOriginalFilename()
                : "leaf.jpg";

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

        body.add(fieldName, new ByteArrayResource(image.getBytes()) {
            @Override
            public String getFilename() {
                return filename;
            }
        });

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        try {
            String json = restTemplate.postForObject(
                    url,
                    new HttpEntity<>(body, headers),
                    String.class
            );

            return objectMapper.readTree(json);

        } catch (ResourceAccessException e) {
            throw new RuntimeException(
                    "Model service is not running. Start FastAPI on " + url,
                    e
            );

        } catch (HttpStatusCodeException e) {
            throw new RuntimeException(
                    "Model service error (" + e.getStatusCode().value() + "): "
                            + e.getResponseBodyAsString(),
                    e
            );
        }
    }
}
