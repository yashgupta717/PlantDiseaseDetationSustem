package com.plant.farmeraiassistent.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import com.plant.farmeraiassistent.dto.DiseaseResponse;
import com.plant.farmeraiassistent.entity.DiseaseHistory;
import com.plant.farmeraiassistent.entity.User;
import com.plant.farmeraiassistent.service.AuthService;
import com.plant.farmeraiassistent.service.DiseaseHistoryService;
import com.plant.farmeraiassistent.service.DiseaseService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/disease")
public class DiseaseController {

    private final DiseaseService diseaseService;
    private final DiseaseHistoryService diseaseHistoryService;
    private final AuthService authService;

    public DiseaseController(
            DiseaseService diseaseService,
            DiseaseHistoryService diseaseHistoryService,
            AuthService authService) {

        this.diseaseService = diseaseService;
        this.diseaseHistoryService = diseaseHistoryService;
        this.authService = authService;
    }


    @PostMapping("/stability")
    public ResponseEntity<?> predictStability(
            @RequestParam("image") MultipartFile image) {

        try {
            JsonNode result = diseaseService.predictStability(image);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(result.toString());

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity
                    .internalServerError()
                    .body(e.getMessage());
        }
    }


    @PostMapping("/detect")
    public ResponseEntity<?> detectDisease(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "engine", required = false) String engine,
            Authentication authentication) {

        try {

            // Detect disease
            DiseaseResponse result =
                    diseaseService.detect(image, engine);

            // ==========================================
            // SAVE HISTORY ONLY FOR LOGGED-IN USER
            // ==========================================

            // "Not sure" results are not saved in history
            if (result.isConfident()
                    && authentication != null
                    && authentication.isAuthenticated()
                    && !"anonymousUser".equals(authentication.getName())) {

                String email = authentication.getName();

                User user =
                        authService.getUserByEmail(email);

                String cure =
                        "Prevention: "
                                + String.join("; ", result.getPrevention())
                                + "\nChemical Treatment: "
                                + String.join("; ", result.getChemicalTreatment())
                                + "\nBiological Treatment: "
                                + String.join("; ", result.getBiologicalTreatment());

                DiseaseHistory history =
                        new DiseaseHistory(
                                user,
                                result.getCrop(),
                                result.getDisease(),
                                cure,
                                null,
                                LocalDateTime.now()
                        );

                diseaseHistoryService.saveHistory(history);
            }

            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(e.getMessage());

        } catch (Exception e) {

            e.printStackTrace();
            return ResponseEntity
                    .internalServerError()
                    .body(e.getMessage());
        }
    }
}