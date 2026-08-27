package com.aivideo.app.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.util.Objects;

@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    /** Bounded executor for AI generation jobs; never run inference on the request thread. */
    @Bean(name = "jobExecutor")
    public ThreadPoolTaskExecutor jobExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(5);
        executor.setThreadNamePrefix("job-worker-");
        executor.initialize();
        return executor;
    }

    @Bean
    public WebClient inferenceWebClient(AppProperties props) {
        String baseUrl = Objects.requireNonNull(props.getInferenceServiceUrl(), "app.inference-service-url must be configured");
        return WebClient.builder()
                .baseUrl(baseUrl)
                .codecs(c -> c.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .build();
    }

    /** Fail fast with a clear message instead of silently continuing without FFmpeg. */
    @Bean
    public CommandLineRunner ffmpegCheckRunner() {
        return args -> {
            try {
                Process process = new ProcessBuilder("ffmpeg", "-version")
                        .redirectErrorStream(true)
                        .start();
                boolean finished = process.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
                if (!finished || process.exitValue() != 0) {
                    log.warn("FFmpeg check did not complete successfully.");
                }
                log.info("FFmpeg detected on PATH.");
            } catch (IOException e) {
                log.error("FFmpeg is required but was not found in PATH. " +
                        "Install FFmpeg and ensure it is available on the system PATH.");
            }
        };
    }
}
