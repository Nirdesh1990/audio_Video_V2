package com.aivideo.app.dto;

import java.util.UUID;

public record JobStatusResponse(
        UUID jobId,
        String status,
        int progress,
        String currentStage,
        String errorCode,
        String errorMessage,
        Double lipsyncConfidence,
        boolean videoAvailable
) {
}
