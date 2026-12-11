package com.plant.farmeraiassistent.controller;

import com.plant.farmeraiassistent.dto.MarketResponse;
import com.plant.farmeraiassistent.service.MarketService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/market")
public class MarketController {

    private final MarketService marketService;

    public MarketController(MarketService marketService) {
        this.marketService = marketService;
    }

    @GetMapping
    public List<MarketResponse> getMarketPrices() {
        return marketService.getPrices();
    }
}
