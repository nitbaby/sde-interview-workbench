package dev.tripdesk.lab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Proves the N+1 with numbers. NOT @Transactional on purpose: a test-wide transaction would share one
 * persistence context and hide the lazy loads. Each request runs its own transaction, like production.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NPlusOneLabTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @BeforeEach
    void seed() throws Exception {
        mvc.perform(post("/api/lab/seed").param("trips", "20").param("bookingsPerTrip", "3")).andExpect(status().isOk());
    }

    JsonNode call(String path) throws Exception {
        return json.readTree(mvc.perform(get("/api/lab/n-plus-one/" + path)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    @Test
    void slowIsNPlusOne() throws Exception {
        JsonNode r = call("slow");
        assertThat(r.get("trips").asInt()).isGreaterThanOrEqualTo(20);
        assertThat(r.get("statementCount").asLong()).isEqualTo(r.get("trips").asLong() + 1);  // 1 + N
    }

    @Test
    void fixedVersionsUseOneStatement() throws Exception {
        for (String fast : new String[] {"fast-join-fetch", "fast-entity-graph"}) {
            JsonNode r = call(fast);
            assertThat(r.get("statementCount").asLong()).as(fast).isEqualTo(1);
            assertThat(r.get("bookings").asInt()).as(fast).isGreaterThanOrEqualTo(60);
        }
    }
}
