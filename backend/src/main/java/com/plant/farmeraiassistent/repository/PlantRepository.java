package com.plant.farmeraiassistent.repository;

import com.plant.farmeraiassistent.entity.Plant;
import com.plant.farmeraiassistent.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PlantRepository extends JpaRepository<Plant, Long> {
    List<Plant> findByUserOrderByCreatedAtDesc(User user);
    Optional<Plant> findByIdAndUser(Long id, User user);
}