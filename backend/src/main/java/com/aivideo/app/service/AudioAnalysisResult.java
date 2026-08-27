package com.aivideo.app.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AudioAnalysisResult(
        double durationSeconds,
        double bpm,
        List<Double> beats,
        JsonNode energy,
        List<SceneDto> scenes
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SceneDto(double start, double end, String type, String visualPrompt) {
    }
}
