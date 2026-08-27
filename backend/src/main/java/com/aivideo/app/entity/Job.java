package com.aivideo.app.entity;

import com.aivideo.app.model.JobStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

import java.time.Instant;
import java.util.UUID;

@Entity
public class Job {

    @Id
    private UUID id;

    private String originalFileName;
    private String audioPath;
    private String characterImagePath;
    private String outputVideoPath;

    private JobStatus status = JobStatus.PENDING;
    private int progress = 0;
    private String currentStage = "Queued";

    @Lob
    private String errorMessage;

    private String errorCode;

    private Double durationSeconds;
    private Double lipsyncConfidence;

    private Instant createdAt = Instant.now();
    private Instant completedAt;

    public static Job newJob(String originalFileName) {
        Job job = new Job();
        job.setId(UUID.randomUUID());
        job.setOriginalFileName(originalFileName);
        return job;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getAudioPath() {
        return audioPath;
    }

    public void setAudioPath(String audioPath) {
        this.audioPath = audioPath;
    }

    public String getCharacterImagePath() {
        return characterImagePath;
    }

    public void setCharacterImagePath(String characterImagePath) {
        this.characterImagePath = characterImagePath;
    }

    public String getOutputVideoPath() {
        return outputVideoPath;
    }

    public void setOutputVideoPath(String outputVideoPath) {
        this.outputVideoPath = outputVideoPath;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public Double getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Double durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public Double getLipsyncConfidence() {
        return lipsyncConfidence;
    }

    public void setLipsyncConfidence(Double lipsyncConfidence) {
        this.lipsyncConfidence = lipsyncConfidence;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
