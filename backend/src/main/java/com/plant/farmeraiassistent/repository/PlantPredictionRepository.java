package com.plant.farmeraiassistent.repository;

import com.plant.farmeraiassistent.entity.Plant;
import com.plant.farmeraiassistent.entity.PlantPrediction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PlantPredictionRepository extends JpaRepository<PlantPrediction, Long> {
    List<PlantPrediction> findByPlantOrderByCreatedAtAsc(Plant plant);
}