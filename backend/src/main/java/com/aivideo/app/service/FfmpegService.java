package com.aivideo.app.service;

import com.aivideo.app.exception.JobProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Thin wrapper around the `ffmpeg`/`ffprobe` binaries used for muxing and output validation. */
@Service
public class FfmpegService {

    private static final Logger log = LoggerFactory.getLogger(FfmpegService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    public double probeDurationSeconds(Path mediaFile) {
        try {
            Process process = new ProcessBuilder(
                    "ffprobe", "-v", "error",
                    "-show_entries", "format=duration:stream=duration",
                    "-of", "json", mediaFile.toString())
                    .redirectErrorStream(false)
                    .start();
            String output = new String(process.getInputStream().readAllBytes());
            boolean finished = process.waitFor(30, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new JobProcessingException("FFPROBE_TIMEOUT", "ffprobe timed out", false);
            }
            JsonNode root = objectMapper.readTree(output);
            double duration = root.path("format").path("duration").asDouble(-1);
            if (duration <= 0 && root.has("streams") && root.path("streams").isArray()) {
                for (JsonNode stream : root.path("streams")) {
                    double streamDuration = stream.path("duration").asDouble(-1);
                    if (streamDuration > 0) {
                        return streamDuration;
                    }
                }
            }
            return duration;
        } catch (IOException | InterruptedException e) {
            throw new JobProcessingException("FFPROBE_FAILED", "Failed to probe media duration: " + e.getMessage(), e, true);
        }
    }

    public boolean hasVideoAndAudioStream(Path mediaFile) {
        try {
            Process process = new ProcessBuilder(
                    "ffprobe", "-v", "error",
                    "-show_entries", "stream=codec_type",
                    "-of", "json", mediaFile.toString())
                    .start();
            String output = new String(process.getInputStream().readAllBytes());
            process.waitFor(30, TimeUnit.SECONDS);
            JsonNode streams = objectMapper.readTree(output).path("streams");
            boolean hasVideo = false;
            boolean hasAudio = false;
            for (JsonNode s : streams) {
                String type = s.path("codec_type").asText("");
                if ("video".equals(type)) hasVideo = true;
                if ("audio".equals(type)) hasAudio = true;
            }
            return hasVideo && hasAudio;
        } catch (IOException | InterruptedException e) {
            throw new JobProcessingException("FFPROBE_FAILED", "Failed to inspect streams: " + e.getMessage(), e, true);
        }
    }

    /** Mux a (possibly silent) video with the original audio, keeping the shorter of the two. */
    public void muxAudioIntoVideo(Path silentVideo, Path audio, Path output) {
        runFfmpeg(
                "-y",
                "-i", silentVideo.toString(),
                "-i", audio.toString(),
                "-map", "0:v:0",
                "-map", "1:a:0",
                "-c:v", "libx264",
                "-pix_fmt", "yuv420p",
                "-c:a", "aac",
                "-shortest",
                output.toString()
        );
    }

    /** Cut the audio down to the first {@code maxDurationSeconds} seconds, re-encoding to keep the format stable. */
    public void trimAudio(Path input, Path output, double maxDurationSeconds) {
        runFfmpeg(
                "-y",
                "-i", input.toString(),
                "-t", String.valueOf(maxDurationSeconds),
                output.toString()
        );
    }

    public void runFfmpeg(String... args) {
        try {
            String[] command = new String[args.length + 1];
            command[0] = "ffmpeg";
            System.arraycopy(args, 0, command, 1, args.length);
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .start();
            String log = new String(process.getInputStream().readAllBytes());
            boolean finished = process.waitFor(300, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new JobProcessingException("FFMPEG_TIMEOUT", "ffmpeg timed out", true);
            }
            if (process.exitValue() != 0) {
                log.lines().skip(Math.max(0, log.lines().count() - 20)).forEach(l -> FfmpegService.log.warn(l));
                throw new JobProcessingException("FFMPEG_FAILED", "ffmpeg command failed with exit code " + process.exitValue(), true);
            }
        } catch (IOException | InterruptedException e) {
            throw new JobProcessingException("FFMPEG_FAILED", "Failed to run ffmpeg: " + e.getMessage(), e, true);
        }
    }

    public boolean isValidOutput(Path output, double expectedDurationSeconds, double toleranceSeconds) {
        if (!Files.exists(output)) {
            return false;
        }
        try {
            if (Files.size(output) <= 0) {
                return false;
            }
        } catch (IOException e) {
            return false;
        }
        if (!hasVideoAndAudioStream(output)) {
            return false;
        }
        double actual = probeDurationSeconds(output);
        return actual > 0 && Math.abs(actual - expectedDurationSeconds) <= toleranceSeconds;
    }
}
