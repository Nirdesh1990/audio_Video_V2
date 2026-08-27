package com.aivideo.app.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JobProgressTest {

    @Test
    void testProgressValues() {
        assertEquals(0, JobProgress.of(JobStatus.PENDING));
        assertEquals(5, JobProgress.of(JobStatus.VALIDATING_AUDIO));
        assertEquals(15, JobProgress.of(JobStatus.ANALYZING_AUDIO));
        assertEquals(30, JobProgress.of(JobStatus.GENERATING_CHARACTER));
        assertEquals(65, JobProgress.of(JobStatus.GENERATING_LIPSYNC));
        assertEquals(85, JobProgress.of(JobStatus.COMPOSING_VIDEO));
        assertEquals(95, JobProgress.of(JobStatus.VALIDATING_OUTPUT));
        assertEquals(100, JobProgress.of(JobStatus.COMPLETE));
        assertEquals(100, JobProgress.of(JobStatus.WARNING));
        assertEquals(-1, JobProgress.of(JobStatus.FAILED));
    }

    @Test
    void testStageLabels() {
        assertNotNull(JobProgress.labelOf(JobStatus.PENDING));
        assertNotNull(JobProgress.labelOf(JobStatus.COMPLETE));
        assertNotNull(JobProgress.labelOf(JobStatus.FAILED));
    }
}

