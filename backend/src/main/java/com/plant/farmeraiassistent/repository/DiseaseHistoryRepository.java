package com.plant.farmeraiassistent.repository;

import com.plant.farmeraiassistent.entity.DiseaseHistory;
import com.plant.farmeraiassistent.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiseaseHistoryRepository
        extends JpaRepository<DiseaseHistory, Long> {

    List<DiseaseHistory> findByUserOrderByCreatedAtDesc(User user);
}