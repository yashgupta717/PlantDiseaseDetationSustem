package com.plant.farmeraiassistent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonNode;
import com.plant.farmeraiassistent.client.KindwiseClient;
import com.plant.farmeraiassistent.client.PlantModelClient;
import com.plant.farmeraiassistent.dto.DiseaseResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class DiseaseService {

    private final KindwiseClient kindwiseClient;
    private final PlantModelClient plantModelClient;

    @Value("${disease.engine:local}")
    private String defaultEngine;

    public DiseaseService(KindwiseClient kindwiseClient,
                          PlantModelClient plantModelClient) {
        this.kindwiseClient = kindwiseClient;
        this.plantModelClient = plantModelClient;
    }

    /** engine = "local" (own CNN) or "kindwise"; null -> default from properties */
    public DiseaseResponse detect(MultipartFile image, String engine)
            throws IOException {

        String use = (engine == null || engine.isBlank()) ? defaultEngine : engine;

        return "kindwise".equalsIgnoreCase(use)
                ? detectDisease(image)
                : detectDiseaseLocal(image);
    }

    public DiseaseResponse detectDiseaseLocal(MultipartFile image)
            throws IOException {

        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("Please upload an image.");
        }

        JsonNode r = plantModelClient.predict(image);

        if (r == null || !r.hasNonNull("prediction")) {
            throw new RuntimeException("Invalid response from the model service");
        }

        // "Tomato___Early_blight" -> crop "Tomato", disease "Early blight"
        String[] parts = r.get("prediction").asText().split("___", 2);
        String crop = clean(parts[0]);
        String disease = parts.length > 1 ? clean(parts[1]) : "Unknown";

        double confidence = r.path("confidence").asDouble();
        boolean confident = r.path("is_confident").asBoolean(true);

        DiseaseResponse res = new DiseaseResponse();
        res.setCrop(crop);
        res.setCropConfidence(confidence);
        res.setDisease(disease);
        res.setDiseaseConfidence(confidence);
        res.setScientificName("N/A");
        res.setConfident(confident);
        res.setEngine("local");
        res.setMessage(r.path("message").asText(""));
        res.setDescription(confident
                ? "Predicted by our own CNN model (MobileNetV2, trained on PlantVillage). "
                  + "This is only an estimate; consult an agriculture expert before treatment."
                : "Not sure about this photo. Please upload a clearer photo of a single leaf.");
        res.setPrevention(new ArrayList<>());
        res.setChemicalTreatment(new ArrayList<>());
        res.setBiologicalTreatment(new ArrayList<>());
        return res;
    }

    private String clean(String s) {
        String t = s.replace("_", " ").trim();
        return t.isEmpty() ? "Unknown" : t;
    }

    public DiseaseResponse detectDisease(MultipartFile image)
            throws IOException {

        // Validate image
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please upload an image."
            );
        }

        // Send image to Kindwise
        JsonNode response =
                kindwiseClient.identifyPlant(image.getBytes());

        // Root result
        JsonNode result =
                response.get("result");

        if (result == null) {
            throw new RuntimeException(
                    "Invalid response from disease detection API"
            );
        }

        // ==============================
        // CROP
        // ==============================

        JsonNode cropSuggestions =
                result.path("crop")
                        .path("suggestions");

        if (cropSuggestions.isEmpty()) {
            throw new IllegalArgumentException(
                    "Could not identify the crop. Please upload a clear photo of a plant leaf."
            );
        }

        JsonNode crop =
                cropSuggestions.get(0);

        // ==============================
        // DISEASE
        // ==============================

        JsonNode diseaseSuggestions =
                result.path("disease")
                        .path("suggestions");

        if (diseaseSuggestions.isEmpty()) {
            throw new IllegalArgumentException(
                    "Could not identify a disease. Please upload a clearer photo "
                            + "of an affected leaf."
            );
        }

        JsonNode disease =
                diseaseSuggestions.get(0);

        JsonNode details =
                disease.path("details");

        JsonNode treatment =
                details.path("treatment");

        // ==============================
        // CREATE RESPONSE
        // ==============================

        DiseaseResponse responseDto =
                new DiseaseResponse();
        responseDto.setEngine("kindwise");

        responseDto.setCrop(
                crop.path("name")
                        .asText("Unknown")
        );

        responseDto.setCropConfidence(
                crop.path("probability")
                        .asDouble() * 100
        );

        responseDto.setDisease(
                disease.path("name")
                        .asText("Unknown")
        );

        responseDto.setDiseaseConfidence(
                disease.path("probability")
                        .asDouble() * 100
        );

        responseDto.setScientificName(
                disease.path("scientific_name")
                        .asText("N/A")
        );

        responseDto.setDescription(
                details.path("description")
                        .asText("No description available.")
        );

        responseDto.setPrevention(
                convertToList(
                        treatment.path("prevention")
                )
        );

        responseDto.setChemicalTreatment(
                convertToList(
                        treatment.path("chemical treatment")
                )
        );

        responseDto.setBiologicalTreatment(
                convertToList(
                        treatment.path("biological treatment")
                )
        );

        return responseDto;
    }

    // ==============================
    // JSON ARRAY → JAVA LIST
    // ==============================

    private List<String> convertToList(JsonNode node) {

        List<String> list =
                new ArrayList<>();

        if (node.isArray()) {

            for (JsonNode item : node) {
                list.add(item.asText());
            }
        }

        return list;
    }

    public JsonNode predictStability(MultipartFile image) throws IOException {

        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please upload an image."
            );
        }

        JsonNode result = plantModelClient.predictStability(image);

        if (result == null
                || !result.hasNonNull("original_prediction")
                || !result.hasNonNull("stability")
                || !result.hasNonNull("variation_predictions")) {

            throw new RuntimeException(
                    "Invalid stability response from the model service."
            );
        }

        return result;
    }

}