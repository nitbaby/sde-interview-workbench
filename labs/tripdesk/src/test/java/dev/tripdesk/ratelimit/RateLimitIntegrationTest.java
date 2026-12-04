package dev.tripdesk.ratelimit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"tripdesk.rate-limit.enabled=true", "tripdesk.rate-limit.capacity=3",
        "tripdesk.rate-limit.refill-per-second=0.001"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RateLimitIntegrationTest {
    @Autowired MockMvc mvc;

    @Test
    void burstThen429() throws Exception {
        for (int i = 0; i < 3; i++) mvc.perform(get("/api/trips").header("X-Api-Key", "it")).andExpect(status().isOk());
        mvc.perform(get("/api/trips").header("X-Api-Key", "it")).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }
}
