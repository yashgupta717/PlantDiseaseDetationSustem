package com.plant.farmeraiassistent.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.plant.farmeraiassistent.client.MarketClient;
import com.plant.farmeraiassistent.dto.MarketResponse;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@Service
public class MarketService {

    private static final long CACHE_MS = 15 * 60 * 1000L;
    private static final File SNAPSHOT = new File("market-cache.json");

    private final MarketClient marketClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private List<MarketResponse> cache = List.of();
    private long cachedAt = 0;

    public MarketService(MarketClient marketClient) {
        this.marketClient = marketClient;
    }

    public synchronized List<MarketResponse> getPrices() {

        if (!cache.isEmpty()
                && System.currentTimeMillis() - cachedAt < CACHE_MS) {
            return cache;
        }

        try {
            List<MarketResponse> fresh = aggregate(marketClient.getRecords());
            cache = fresh;
            cachedAt = System.currentTimeMillis();
            saveSnapshot(fresh);
            return fresh;

        } catch (RuntimeException e) {
            // API down / blocked: serve the last successful result if we have one
            List<MarketResponse> old = !cache.isEmpty() ? cache : loadSnapshot();
            if (!old.isEmpty()) {
                System.out.println("Market API failed (" + e.getMessage()
                        + "), serving last saved prices.");
                return old;
            }
            throw e;
        }
    }

    private List<MarketResponse> aggregate(List<JsonNode> records) {

        class Acc {
            double sum, min = Double.MAX_VALUE, max = 0;
            int n;
            String date = "";
            final TreeSet<String> states = new TreeSet<>();
        }

        Map<String, Acc> grouped = new LinkedHashMap<>();

        for (JsonNode r : records) {
            String name = text(r, "commodity").trim();
            if (name.isEmpty()) continue;

            double modal = parse(text(r, "modal_price"), 0);
            if (modal <= 0) continue;

            Acc a = grouped.computeIfAbsent(name, k -> new Acc());
            a.sum += modal;
            a.n++;
            a.min = Math.min(a.min, parse(text(r, "min_price"), modal));
            a.max = Math.max(a.max, parse(text(r, "max_price"), modal));
            String st = text(r, "state").trim();
            if (!st.isEmpty()) a.states.add(st);
            String d = text(r, "arrival_date");
            if (!d.isEmpty()) a.date = d;
        }

        List<MarketResponse> result = new ArrayList<>();
        grouped.forEach((name, a) -> {
            MarketResponse m = new MarketResponse();
            m.setCrop(name);
            m.setPrice(Math.round(a.sum / a.n));
            m.setMinPrice(a.min == Double.MAX_VALUE ? 0 : a.min);
            m.setMaxPrice(a.max);
            m.setUnit("₹/Quintal");
            m.setState(String.join(", ", a.states));
            m.setDate(a.date);
            result.add(m);
        });

        if (result.isEmpty()) {
            throw new RuntimeException(
                    "Got data from data.gov.in but could not read the price fields.");
        }
        return result;
    }

    /** Field lookup that ignores upper/lower case (modal_price vs Modal_Price). */
    private String text(JsonNode r, String field) {
        JsonNode v = r.get(field);
        if (v == null) {
            var it = r.fieldNames();
            while (it.hasNext()) {
                String f = it.next();
                if (f.equalsIgnoreCase(field)) {
                    v = r.get(f);
                    break;
                }
            }
        }
        return v == null || v.isNull() ? "" : v.asText("");
    }

    private double parse(String v, double fallback) {
        try {
            double d = Double.parseDouble(v.trim());
            return d > 0 ? d : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private void saveSnapshot(List<MarketResponse> list) {
        try {
            objectMapper.writeValue(SNAPSHOT, list);
        } catch (Exception ignored) {
        }
    }

    private List<MarketResponse> loadSnapshot() {
        try {
            if (SNAPSHOT.exists()) {
                return objectMapper.readValue(SNAPSHOT,
                        new TypeReference<List<MarketResponse>>() {});
            }
        } catch (Exception ignored) {
        }
        return List.of();
    }
}
