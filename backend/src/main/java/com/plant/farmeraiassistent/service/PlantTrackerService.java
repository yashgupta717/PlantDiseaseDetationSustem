package com.plant.farmeraiassistent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.plant.farmeraiassistent.client.PlantModelClient;
import com.plant.farmeraiassistent.entity.Plant;
import com.plant.farmeraiassistent.entity.PlantPrediction;
import com.plant.farmeraiassistent.entity.User;
import com.plant.farmeraiassistent.repository.PlantPredictionRepository;
import com.plant.farmeraiassistent.repository.PlantRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
public class PlantTrackerService {

    private final PlantRepository plantRepo;
    private final PlantPredictionRepository predRepo;
    private final PlantModelClient modelClient;

    public PlantTrackerService(PlantRepository plantRepo,
                               PlantPredictionRepository predRepo,
                               PlantModelClient modelClient) {
        this.plantRepo = plantRepo;
        this.predRepo = predRepo;
        this.modelClient = modelClient;
    }

    public Plant createPlant(User user, String name) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Plant name is required");
        if (name.trim().length() > 100)
            throw new IllegalArgumentException("Plant name is too long (max 100)");
        Plant p = new Plant();
        p.setUser(user);
        p.setName(name.trim());
        return plantRepo.save(p);
    }

    public List<Plant> listPlants(User user) {
        return plantRepo.findByUserOrderByCreatedAtDesc(user);
    }

    private Plant owned(User user, Long id) {
        return plantRepo.findByIdAndUser(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Plant not found"));
    }

    public PlantPrediction addPrediction(User user, Long plantId, MultipartFile image)
            throws IOException {
        Plant plant = owned(user, plantId);
        if (image == null || image.isEmpty())
            throw new IllegalArgumentException("Please upload an image.");

        JsonNode r = modelClient.predict(image);
        if (r == null || !r.hasNonNull("prediction"))
            throw new RuntimeException("Invalid response from the model service");

        return predRepo.save(new PlantPrediction(
                plant,
                r.get("prediction").asText(),
                r.path("confidence").asDouble(),
                r.path("is_confident").asBoolean(true)));
    }

    public Map<String, Object> timeline(User user, Long plantId) {
        Plant plant = owned(user, plantId);
        List<PlantPrediction> list = predRepo.findByPlantOrderByCreatedAtAsc(plant);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("plant", Map.of("id", plant.getId(), "name", plant.getName()));
        out.put("predictions", list);
        out.put("summary", summarize(list));
        return out;
    }

    private Map<String, Object> summarize(List<PlantPrediction> list) {
        int n = list.size();
        int flips = 0, notSure = 0;
        Map<String, Integer> counts = new LinkedHashMap<>();

        for (int i = 0; i < n; i++) {
            PlantPrediction p = list.get(i);
            counts.merge(p.getPredictedClass(), 1, Integer::sum);
            if (!p.isConfident()) notSure++;
            if (i > 0 && !p.getPredictedClass().equals(list.get(i - 1).getPredictedClass()))
                flips++;
        }

        Map.Entry<String, Integer> top = counts.entrySet().stream()
                .max(Map.Entry.comparingByValue()).orElse(null);

        Map<String, Object> s = new LinkedHashMap<>();
        s.put("predictions", n);
        s.put("flips", flips);                       // kitni baar jawab pichle se alag aaya
        s.put("distinctClasses", counts.size());
        s.put("notSureCount", notSure);
        s.put("mostCommonClass", top == null ? null : top.getKey());
        s.put("consistencyPercent", top == null ? null
                : Math.round(top.getValue() * 10000.0 / n) / 100.0);
        s.put("confidenceChange", n < 2 ? null
                : Math.round((list.get(n - 1).getConfidence() - list.get(0).getConfidence()) * 100) / 100.0);
        s.put("sameAsPrevious", n < 2 ? null
                : list.get(n - 1).getPredictedClass().equals(list.get(n - 2).getPredictedClass()));
        return s;
    }
}