package com.aivideo.app.controller;

import com.aivideo.app.service.InferenceClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    private final InferenceClient inferenceClient;

    public HealthController(InferenceClient inferenceClient) {
        this.inferenceClient = inferenceClient;
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        boolean inferenceUp = inferenceClient.isHealthy();
        return Map.of(
                "status", "UP",
                "inferenceService", inferenceUp ? "UP" : "DOWN"
        );
    }
}
