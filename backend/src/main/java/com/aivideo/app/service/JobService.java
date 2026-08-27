package com.aivideo.app.service;

import com.aivideo.app.config.AppProperties;
import com.aivideo.app.entity.Job;
import com.aivideo.app.exception.JobProcessingException;
import com.aivideo.app.model.JobProgress;
import com.aivideo.app.model.JobStatus;
import com.aivideo.app.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);
    private final JobRepository jobRepository;
    private final StorageService storageService;
    private final FfmpegService ffmpegService;
    private final InferenceClient inferenceClient;
    private final AppProperties props;

    public JobService(JobRepository jobRepository, StorageService storageService, FfmpegService ffmpegService,
                       InferenceClient inferenceClient, AppProperties props) {
        this.jobRepository = jobRepository;
        this.storageService = storageService;
        this.ffmpegService = ffmpegService;
        this.inferenceClient = inferenceClient;
        this.props = props;
    }

    @Transactional
    public Job createJob(MultipartFile audio, MultipartFile image, String prompt, String style, String resolution) {
        if (audio == null || audio.isEmpty()) {
            throw new IllegalArgumentException("An audio file is required.");
        }
        Job job = Job.newJob(audio.getOriginalFilename());
        try {
            storageService.createJobDirectories(job.getId());
            Path audioPath = storageService.saveAudio(job.getId(), audio);
            job.setAudioPath(audioPath.toString());

            if (image != null && !image.isEmpty()) {
                Path imagePath = storageService.saveCharacterImage(job.getId(), image);
                job.setCharacterImagePath(imagePath.toString());
            }
        } catch (IOException e) {
            throw new JobProcessingException("STORAGE_FAILED", "Could not store uploaded files: " + e.getMessage(), e, false);
        }
        job.setStatus(JobStatus.PENDING);
        job.setProgress(JobProgress.of(JobStatus.PENDING));
        job.setCurrentStage(JobProgress.labelOf(JobStatus.PENDING));
        jobRepository.save(job);

        processJobAsync(job.getId(), prompt, style, resolution == null || resolution.isBlank() ? props.getVideo().getDefaultResolution() : resolution);
        return job;
    }

    @Async("jobExecutor")
    public void processJobAsync(UUID jobId, String prompt, String style, String resolution) {
        try {
            runPipeline(jobId, prompt, style, resolution);
        } catch (JobProcessingException e) {
            failJob(jobId, e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected job failure", e);
            failJob(jobId, "INTERNAL_ERROR", e.getMessage());
        }
    }

    private void runPipeline(UUID jobId, String prompt, String style, String resolution) {
        Job job = getOrThrow(jobId);
        Path audioPath = Path.of(job.getAudioPath());

        advance(job, JobStatus.VALIDATING_AUDIO);
        double duration = ffmpegService.probeDurationSeconds(audioPath);
        if (duration <= 0) {
            throw new JobProcessingException("INVALID_AUDIO", "Could not read a valid duration from the uploaded audio.", false);
        }
        // Audio must never be trimmed: the source song is used in full for analysis, lip-sync
        // and the final composition so the output preserves the complete original audio.
        job.setDurationSeconds(duration);
        jobRepository.save(job);

        if (!inferenceClient.isHealthy()) {
            throw new JobProcessingException("INFERENCE_SERVICE_UNAVAILABLE",
                    "The Python inference service is not reachable. Start it with scripts/start-inference.bat.", true);
        }

        advance(job, JobStatus.ANALYZING_AUDIO);
        AudioAnalysisResult analysis = inferenceClient.analyzeAudio(audioPath.toString());

        advance(job, JobStatus.GENERATING_CHARACTER);
        Path characterOut = storageService.jobDir(jobId).resolve("intermediate").resolve("character.png");
        InferenceClient.CharacterResult character = inferenceClient.generateCharacter(
                job.getCharacterImagePath(), prompt, style, characterOut.toString());
        job.setCharacterImagePath(character.characterPath());
        jobRepository.save(job);

        advance(job, JobStatus.GENERATING_LIPSYNC);
        Path lipsyncOut = storageService.jobDir(jobId).resolve("intermediate").resolve("character_lipsync.mp4");
        InferenceClient.LipsyncResult lipsync = inferenceClient.generateLipsync(
                character.characterPath(), audioPath.toString(), lipsyncOut.toString(),
                props.getVideo().getFps(), resolution);
        job.setLipsyncConfidence(lipsync.confidence());
        jobRepository.save(job);

        advance(job, JobStatus.COMPOSING_VIDEO);
        List<Map<String, Object>> scenes = analysis.scenes() == null ? List.of() :
                analysis.scenes().stream().map(JobService::toSceneMap).toList();
        Path finalOut = storageService.jobDir(jobId).resolve("output").resolve("final.mp4");
        InferenceClient.ComposeResult composeResult = inferenceClient.composeVideo(
                lipsync.videoPath(), audioPath.toString(), scenes, finalOut.toString(), resolution);

        advance(job, JobStatus.VALIDATING_OUTPUT);
        Path finalVideo = Path.of(composeResult.finalVideoPath());
        boolean valid = ffmpegService.isValidOutput(finalVideo, duration, props.getDurationToleranceSeconds());
        if (!valid) {
            throw new JobProcessingException("OUTPUT_VALIDATION_FAILED",
                    "Generated video failed duration/stream validation.", true);
        }

        job.setOutputVideoPath(finalVideo.toString());
        double threshold = props.getLipsync().getConfidenceThreshold();
        if (lipsync.confidence() < threshold) {
            job.setStatus(JobStatus.WARNING);
            job.setCurrentStage("Complete with low lip-sync confidence (" + lipsync.confidence() + " < " + threshold + ")");
        } else {
            job.setStatus(JobStatus.COMPLETE);
            job.setCurrentStage(JobProgress.labelOf(JobStatus.COMPLETE));
        }
        job.setProgress(JobProgress.of(job.getStatus()));
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);
    }

    private static String getExtension(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot) : "";
    }

    private void advance(Job job, JobStatus status) {
        job.setStatus(status);
        job.setProgress(JobProgress.of(status));
        job.setCurrentStage(JobProgress.labelOf(status));
        jobRepository.save(job);
        log.info("Job {} -> {} ({}%)", job.getId(), status, job.getProgress());
    }

    private static Map<String, Object> toSceneMap(AudioAnalysisResult.SceneDto scene) {
        Map<String, Object> map = new java.util.HashMap<>();
        map.put("start", scene.start());
        map.put("end", scene.end());
        map.put("type", scene.type());
        map.put("visualPrompt", scene.visualPrompt() == null ? "" : scene.visualPrompt());
        return map;
    }

    @Transactional
    public void failJob(UUID jobId, String errorCode, String message) {
        Objects.requireNonNull(jobId, "jobId must not be null");
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(JobStatus.FAILED);
            job.setErrorCode(errorCode);
            job.setErrorMessage(message);
            job.setCurrentStage("Failed: " + message);
            job.setCompletedAt(Instant.now());
            jobRepository.save(job);
        });
        log.error("Job {} failed [{}]: {}", jobId, errorCode, message);
    }

    public Job getOrThrow(UUID jobId) {
        Objects.requireNonNull(jobId, "jobId must not be null");
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));
    }

    public Optional<Job> find(UUID jobId) {
        Objects.requireNonNull(jobId, "jobId must not be null");
        return jobRepository.findById(jobId);
    }

    public List<Job> listJobs() {
        return jobRepository.findAll();
    }

    @Transactional
    public void deleteJob(UUID jobId) {
        Job job = getOrThrow(jobId);
        try {
            storageService.deleteJobFiles(jobId);
        } catch (IOException e) {
            log.warn("Could not fully delete files for job {}: {}", jobId, e.getMessage());
        }
        jobRepository.delete(Objects.requireNonNull(job));
    }
}
