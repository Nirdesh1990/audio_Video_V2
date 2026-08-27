package com.aivideo.app.controller;

import com.aivideo.app.entity.Job;
import com.aivideo.app.model.JobStatus;
import com.aivideo.app.service.JobService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class JobControllerTest {

    static class StubJobService extends JobService {
        private final Job sampleJob;

        StubJobService(Job sampleJob) {
            super(null, null, null, null, null);
            this.sampleJob = sampleJob;
        }

        @Override
        public Job createJob(MultipartFile audio, MultipartFile image, String prompt, String style, String resolution) {
            return sampleJob;
        }

        @Override
        public Job getOrThrow(UUID jobId) {
            return sampleJob;
        }

        @Override
        public List<Job> listJobs() {
            return List.of(sampleJob);
        }
    }

    @Test
    void testCreateJob() throws Exception {
        Job job = Job.newJob("test.mp3");
        JobController controller = new JobController(new StubJobService(job));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        MockMultipartFile audio = new MockMultipartFile("audio", "test.mp3", "audio/mpeg", "audio-content".getBytes());

        mockMvc.perform(multipart("/api/jobs").file(audio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(job.getId().toString()))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void testGetStatus() throws Exception {
        UUID jobId = UUID.randomUUID();
        Job job = Job.newJob("test.mp3");
        job.setId(jobId);
        job.setStatus(JobStatus.COMPLETE);
        job.setProgress(100);
        job.setCurrentStage("Done");
        job.setOutputVideoPath("path/to/final.mp4");

        JobController controller = new JobController(new StubJobService(job));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/jobs/{jobId}/status", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(jobId.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETE"))
                .andExpect(jsonPath("$.progress").value(100))
                .andExpect(jsonPath("$.videoAvailable").value(true));
    }

    @Test
    void testListJobs() throws Exception {
        Job job = Job.newJob("track1.mp3");
        JobController controller = new JobController(new StubJobService(job));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobId").value(job.getId().toString()));
    }
}

