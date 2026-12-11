package com.plant.farmeraiassistent.service;

import com.plant.farmeraiassistent.entity.DiseaseHistory;
import com.plant.farmeraiassistent.entity.User;
import com.plant.farmeraiassistent.repository.DiseaseHistoryRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DiseaseHistoryService {

    private final DiseaseHistoryRepository diseaseHistoryRepository;

    public DiseaseHistoryService(
            DiseaseHistoryRepository diseaseHistoryRepository) {

        this.diseaseHistoryRepository = diseaseHistoryRepository;
    }

    public DiseaseHistory saveHistory(DiseaseHistory history) {

        return diseaseHistoryRepository.save(history);
    }

    public List<DiseaseHistory> getUserHistory(User user) {

        return diseaseHistoryRepository
                .findByUserOrderByCreatedAtDesc(user);
    }
}