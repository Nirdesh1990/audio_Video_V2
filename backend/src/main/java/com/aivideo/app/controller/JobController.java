package com.aivideo.app.controller;

import com.aivideo.app.entity.Job;
import com.aivideo.app.dto.JobCreateResponse;
import com.aivideo.app.dto.JobStatusResponse;
import com.aivideo.app.model.JobStatus;
import com.aivideo.app.service.JobService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<JobCreateResponse> createJob(
            @RequestParam("audio") MultipartFile audio,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "prompt", required = false) String prompt,
            @RequestParam(value = "style", required = false) String style,
            @RequestParam(value = "resolution", required = false) String resolution
    ) {
        Job job = jobService.createJob(audio, image, prompt, style, resolution);
        return ResponseEntity.ok(new JobCreateResponse(job.getId(), job.getStatus().name()));
    }

    @GetMapping("/{jobId}/status")
    public ResponseEntity<JobStatusResponse> getStatus(@PathVariable UUID jobId) {
        Job job = jobService.getOrThrow(jobId);
        boolean videoAvailable = job.getOutputVideoPath() != null &&
                (job.getStatus() == JobStatus.COMPLETE || job.getStatus() == JobStatus.WARNING);
        return ResponseEntity.ok(new JobStatusResponse(
                job.getId(), job.getStatus().name(), job.getProgress(), job.getCurrentStage(),
                job.getErrorCode(), job.getErrorMessage(), job.getLipsyncConfidence(), videoAvailable));
    }

    @GetMapping("/{jobId}/video")
    public ResponseEntity<FileSystemResource> getVideo(@PathVariable UUID jobId) {
        Job job = jobService.getOrThrow(jobId);
        if (job.getStatus() != JobStatus.COMPLETE && job.getStatus() != JobStatus.WARNING) {
            return ResponseEntity.status(409).build();
        }
        Path videoPath = Path.of(job.getOutputVideoPath());
        if (!Files.exists(videoPath)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("video/mp4"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"final.mp4\"")
                .body(new FileSystemResource(Objects.requireNonNull(videoPath)));
    }

    /**
     * Serves the same video but with an "attachment" disposition so the browser downloads the
     * file instead of streaming it inline.
     */
    @GetMapping("/{jobId}/video/download")
    public ResponseEntity<FileSystemResource> downloadVideo(@PathVariable UUID jobId) {
        Job job = jobService.getOrThrow(jobId);
        if (job.getStatus() != JobStatus.COMPLETE && job.getStatus() != JobStatus.WARNING) {
            return ResponseEntity.status(409).build();
        }
        Path videoPath = Path.of(job.getOutputVideoPath());
        if (!Files.exists(videoPath)) {
            return ResponseEntity.notFound().build();
        }
        String originalName = job.getOriginalFileName();
        String baseName = originalName != null && !originalName.isBlank()
                ? originalName.replaceAll("[^a-zA-Z0-9._-]", "_")
                : "final";
        String downloadName = baseName.endsWith(".mp4") ? baseName : baseName + ".mp4";
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("video/mp4"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + downloadName + "\"")
                .body(new FileSystemResource(Objects.requireNonNull(videoPath)));
    }

    @GetMapping
    public ResponseEntity<List<JobStatusResponse>> listJobs() {
        List<JobStatusResponse> result = jobService.listJobs().stream()
                .map(job -> new JobStatusResponse(
                        job.getId(), job.getStatus().name(), job.getProgress(), job.getCurrentStage(),
                        job.getErrorCode(), job.getErrorMessage(), job.getLipsyncConfidence(),
                        job.getOutputVideoPath() != null))
                .toList();
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> deleteJob(@PathVariable UUID jobId) {
        jobService.deleteJob(jobId);
        return ResponseEntity.noContent().build();
    }
}
