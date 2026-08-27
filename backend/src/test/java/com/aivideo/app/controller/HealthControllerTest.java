package com.aivideo.app.controller;

import com.aivideo.app.service.InferenceClient;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.reactive.function.client.WebClient;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HealthControllerTest {

    static class StubInferenceClient extends InferenceClient {
        private final boolean healthy;

        StubInferenceClient(boolean healthy) {
            super(WebClient.builder().build());
            this.healthy = healthy;
        }

        @Override
        public boolean isHealthy() {
            return healthy;
        }
    }

    @Test
    void testHealthEndpointWhenInferenceIsUp() throws Exception {
        HealthController controller = new HealthController(new StubInferenceClient(true));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.inferenceService").value("UP"));
    }

    @Test
    void testHealthEndpointWhenInferenceIsDown() throws Exception {
        HealthController controller = new HealthController(new StubInferenceClient(false));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.inferenceService").value("DOWN"));
    }
}

