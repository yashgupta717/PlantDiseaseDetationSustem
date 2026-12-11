package com.plant.farmeraiassistent.dto;

import lombok.Data;

@Data
public class MarketResponse {

    private String crop;

    /** Average modal price (Rs per quintal) across reporting markets */
    private double price;
    private double minPrice;
    private double maxPrice;

    private String unit;

    /** Comma separated list of states reporting this commodity */
    private String state;

    private String date;
}
