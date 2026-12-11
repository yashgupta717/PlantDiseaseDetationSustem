package com.plant.farmeraiassistent.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "plant_prediction")
@Getter @Setter
public class PlantPrediction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @Column(nullable = false)
    private String predictedClass;      // raw, e.g. Tomato___Early_blight

    @Column(nullable = false)
    private double confidence;          // 0-100 (FastAPI ka scale)

    @Column(nullable = false)
    private boolean confident;          // FastAPI ka is_confident

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public PlantPrediction() {}

    public PlantPrediction(Plant plant, String predictedClass, double confidence, boolean confident) {
        this.plant = plant;
        this.predictedClass = predictedClass;
        this.confidence = confidence;
        this.confident = confident;
    }
}