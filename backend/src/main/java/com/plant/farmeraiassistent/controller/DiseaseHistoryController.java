package com.plant.farmeraiassistent.controller;

import com.plant.farmeraiassistent.entity.DiseaseHistory;
import com.plant.farmeraiassistent.entity.User;
import com.plant.farmeraiassistent.service.AuthService;
import com.plant.farmeraiassistent.service.DiseaseHistoryService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/history")
public class DiseaseHistoryController {

    private final DiseaseHistoryService diseaseHistoryService;
    private final AuthService authService;

    public DiseaseHistoryController(
            DiseaseHistoryService diseaseHistoryService,
            AuthService authService) {

        this.diseaseHistoryService = diseaseHistoryService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<?> getHistory(
            Authentication authentication) {

        String email = authentication.getName();

        User user = authService.getUserByEmail(email);

        List<DiseaseHistory> history =
                diseaseHistoryService.getUserHistory(user);

        return ResponseEntity.ok(history);
    }
}