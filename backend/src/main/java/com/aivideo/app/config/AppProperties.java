package com.aivideo.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** Root folder on disk where per-job input/intermediate/output files live. */
    private String storagePath = "./storage/jobs";

    /** Base URL of the Python FastAPI inference service. */
    private String inferenceServiceUrl = "http://localhost:8000";

    private final Lipsync lipsync = new Lipsync();
    private final Character character = new Character();
    private final Audio audio = new Audio();
    private final Video video = new Video();

    /** Allowed difference between audio and final video duration, in seconds. */
    private double durationToleranceSeconds = 0.5;

    public String getStoragePath() {
        return storagePath;
    }

    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    public String getInferenceServiceUrl() {
        return inferenceServiceUrl;
    }

    public void setInferenceServiceUrl(String inferenceServiceUrl) {
        this.inferenceServiceUrl = inferenceServiceUrl;
    }

    public Lipsync getLipsync() {
        return lipsync;
    }

    public Character getCharacter() {
        return character;
    }

    public Audio getAudio() {
        return audio;
    }

    public Video getVideo() {
        return video;
    }

    public double getDurationToleranceSeconds() {
        return durationToleranceSeconds;
    }

    public void setDurationToleranceSeconds(double durationToleranceSeconds) {
        this.durationToleranceSeconds = durationToleranceSeconds;
    }

    public static class Lipsync {
        private String provider = "SIMPLE";
        private double confidenceThreshold = 0.75;

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public double getConfidenceThreshold() {
            return confidenceThreshold;
        }

        public void setConfidenceThreshold(double confidenceThreshold) {
            this.confidenceThreshold = confidenceThreshold;
        }
    }

    public static class Character {
        private String provider = "LOCAL";

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }
    }

    public static class Audio {
        private boolean vocalSeparationEnabled = false;

        public boolean isVocalSeparationEnabled() {
            return vocalSeparationEnabled;
        }

        public void setVocalSeparationEnabled(boolean vocalSeparationEnabled) {
            this.vocalSeparationEnabled = vocalSeparationEnabled;
        }
    }

    public static class Video {
        private String defaultResolution = "720p";
        private int fps = 25;

        public String getDefaultResolution() {
            return defaultResolution;
        }

        public void setDefaultResolution(String defaultResolution) {
            this.defaultResolution = defaultResolution;
        }

        public int getFps() {
            return fps;
        }

        public void setFps(int fps) {
            this.fps = fps;
        }
    }
}
