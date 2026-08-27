package com.aivideo.app.model;

import java.util.EnumMap;
import java.util.Map;

/** Fixed status-to-percentage mapping described in instructions.md section 19.1. */
public final class JobProgress {

    private static final Map<JobStatus, Integer> BASE_PROGRESS = new EnumMap<>(JobStatus.class);
    private static final Map<JobStatus, String> STAGE_LABELS = new EnumMap<>(JobStatus.class);

    static {
        BASE_PROGRESS.put(JobStatus.PENDING, 0);
        BASE_PROGRESS.put(JobStatus.VALIDATING_AUDIO, 5);
        BASE_PROGRESS.put(JobStatus.ANALYZING_AUDIO, 15);
        BASE_PROGRESS.put(JobStatus.GENERATING_CHARACTER, 30);
        BASE_PROGRESS.put(JobStatus.GENERATING_LIPSYNC, 65);
        BASE_PROGRESS.put(JobStatus.COMPOSING_VIDEO, 85);
        BASE_PROGRESS.put(JobStatus.VALIDATING_OUTPUT, 95);
        BASE_PROGRESS.put(JobStatus.COMPLETE, 100);
        BASE_PROGRESS.put(JobStatus.WARNING, 100);
        BASE_PROGRESS.put(JobStatus.FAILED, -1);

        STAGE_LABELS.put(JobStatus.PENDING, "Queued");
        STAGE_LABELS.put(JobStatus.VALIDATING_AUDIO, "Validating audio file");
        STAGE_LABELS.put(JobStatus.ANALYZING_AUDIO, "Analyzing beats and energy");
        STAGE_LABELS.put(JobStatus.GENERATING_CHARACTER, "Preparing character");
        STAGE_LABELS.put(JobStatus.GENERATING_LIPSYNC, "Generating synchronized character video");
        STAGE_LABELS.put(JobStatus.COMPOSING_VIDEO, "Composing final scenes");
        STAGE_LABELS.put(JobStatus.VALIDATING_OUTPUT, "Validating output video");
        STAGE_LABELS.put(JobStatus.COMPLETE, "Done");
        STAGE_LABELS.put(JobStatus.WARNING, "Done (with quality warning)");
        STAGE_LABELS.put(JobStatus.FAILED, "Failed");
    }

    private JobProgress() {
    }

    public static int of(JobStatus status) {
        Integer value = BASE_PROGRESS.get(status);
        return value == null ? 0 : value;
    }

    public static String labelOf(JobStatus status) {
        return STAGE_LABELS.getOrDefault(status, status.name());
    }
}
