package com.plant.farmeraiassistent.controller;

import com.plant.farmeraiassistent.dto.CreatePlantRequest;
import com.plant.farmeraiassistent.entity.Plant;
import com.plant.farmeraiassistent.entity.PlantPrediction;
import com.plant.farmeraiassistent.entity.User;
import com.plant.farmeraiassistent.service.AuthService;
import com.plant.farmeraiassistent.service.PlantTrackerService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/plants")
public class PlantController {

    private final PlantTrackerService service;
    private final AuthService authService;

    public PlantController(PlantTrackerService service, AuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    private User user(Authentication a) {
        return authService.getUserByEmail(a.getName());
    }

    @PostMapping
    public Plant create(@RequestBody CreatePlantRequest req, Authentication a) {
        return service.createPlant(user(a), req.getName());
    }

    @GetMapping
    public List<Plant> list(Authentication a) {
        return service.listPlants(user(a));
    }

    @PostMapping("/{id}/predict")
    public PlantPrediction predict(@PathVariable Long id,
                                   @RequestParam("image") MultipartFile image,
                                   Authentication a) throws IOException {
        return service.addPrediction(user(a), id, image);
    }

    @GetMapping("/{id}/timeline")
    public Map<String, Object> timeline(@PathVariable Long id, Authentication a) {
        return service.timeline(user(a), id);
    }
}