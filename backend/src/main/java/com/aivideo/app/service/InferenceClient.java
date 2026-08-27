package com.aivideo.app.service;

import com.aivideo.app.exception.JobProcessingException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Calls the local Python FastAPI inference service. Both processes share the same on-disk storage path. */
@Service
public class InferenceClient {

    private static final Logger log = LoggerFactory.getLogger(InferenceClient.class);
    private final WebClient webClient;
    private static final Duration TIMEOUT = Duration.ofMinutes(5);

    public InferenceClient(WebClient inferenceWebClient) {
        this.webClient = inferenceWebClient;
    }

    public boolean isHealthy() {
        try {
            Map<?, ?> result = webClient.get().uri("/health")
                    .retrieve().bodyToMono(Map.class).block(Duration.ofSeconds(5));
            return result != null && "UP".equals(result.get("status"));
        } catch (Exception e) {
            return false;
        }
    }

    public AudioAnalysisResult analyzeAudio(String audioPath) {
        return post("/analyze-audio", Map.of("audioPath", audioPath), AudioAnalysisResult.class,
                "INFERENCE_SERVICE_UNAVAILABLE", "Audio analysis failed");
    }

    public CharacterResult generateCharacter(String imagePath, String prompt, String style, String outputPath) {
        var body = new java.util.HashMap<String, Object>();
        body.put("imagePath", imagePath);
        body.put("prompt", prompt);
        body.put("style", style);
        body.put("outputPath", outputPath);
        return post("/generate-character", body, CharacterResult.class,
                "CHARACTER_GENERATION_FAILED", "Character generation failed");
    }

    public LipsyncResult generateLipsync(String characterPath, String audioPath, String outputPath, int fps, String resolution) {
        Map<String, Object> body = Map.of(
                "characterPath", characterPath,
                "audioPath", audioPath,
                "outputPath", outputPath,
                "fps", fps,
                "resolution", resolution
        );
        return post("/generate-lipsync", body, LipsyncResult.class,
                "SADTALKER_FAILED", "Lip-sync generation failed");
    }

    public ComposeResult composeVideo(String characterVideoPath, String audioPath, List<Map<String, Object>> scenes,
                                       String outputPath, String resolution) {
        Map<String, Object> body = Map.of(
                "characterVideoPath", characterVideoPath,
                "audioPath", audioPath,
                "scenes", scenes,
                "outputPath", outputPath,
                "resolution", resolution
        );
        return post("/compose-video", body, ComposeResult.class,
                "VIDEO_COMPOSITION_FAILED", "Video composition failed");
    }

    private <T> T post(String uri, Object body, Class<T> responseType, String errorCode, String errorMessage) {
        Objects.requireNonNull(uri, "uri must not be null");
        Objects.requireNonNull(body, "body must not be null");
        Objects.requireNonNull(responseType, "responseType must not be null");
        try {
            T result = webClient.post().uri(uri)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(responseType)
                    .block(TIMEOUT);
            if (result == null) {
                throw new JobProcessingException(errorCode, errorMessage + ": empty response", true);
            }
            return result;
        } catch (WebClientResponseException e) {
            log.error("Inference call to {} failed: {}", uri, e.getResponseBodyAsString());
            throw new JobProcessingException(errorCode, errorMessage + ": " + e.getResponseBodyAsString(), e, true);
        } catch (Exception e) {
            log.error("Inference call to {} failed", uri, e);
            throw new JobProcessingException(errorCode, errorMessage + ": " + e.getMessage(), e, true);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CharacterResult(String characterPath, String providerUsed) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LipsyncResult(String videoPath, double confidence, String providerUsed) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ComposeResult(String finalVideoPath) {
    }
}
