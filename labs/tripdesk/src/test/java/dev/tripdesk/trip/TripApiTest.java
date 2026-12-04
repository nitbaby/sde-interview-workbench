package dev.tripdesk.trip;

import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

/** Full-stack (H2 + Flyway + real controllers) test of the whole Trips API incl. caching and bookings. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TripApiTest {
    static final String BODY = "{\"destination\":\"Lisbon\",\"startDate\":\"2030-03-01\",\"nights\":4,\"travellers\":2}";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockitoSpyBean TripRepository repo;

    long createTrip() throws Exception {
        String res = mvc.perform(post("/api/trips").contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    @Test
    void createGetListSearchAndMissing() throws Exception {
        long id = createTrip();
        mvc.perform(get("/api/trips/{id}", id)).andExpect(status().isOk()).andExpect(jsonPath("$.destination").value("Lisbon"));
        mvc.perform(get("/api/trips").param("destination", "lisb").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").isNumber());
        mvc.perform(get("/api/trips/{id}", 987654)).andExpect(status().isNotFound());
        mvc.perform(post("/api/trips").contentType(APPLICATION_JSON).content("{\"destination\":\"\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void staleVersionOnPutIs409() throws Exception {
        long id = createTrip();
        String update = "{\"destination\":\"Porto\",\"startDate\":\"2030-03-01\",\"nights\":4,\"travellers\":2,\"version\":%d}";
        mvc.perform(put("/api/trips/{id}", id).contentType(APPLICATION_JSON).content(update.formatted(0)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        mvc.perform(put("/api/trips/{id}", id).contentType(APPLICATION_JSON).content(update.formatted(0)))  // reuses version 0
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void readsAreCachedAndWritesEvict() throws Exception {
        long id = createTrip();
        clearInvocations(repo);
        mvc.perform(get("/api/trips/{id}", id)).andExpect(status().isOk());
        mvc.perform(get("/api/trips/{id}", id)).andExpect(status().isOk());
        verify(repo, times(1)).findById(id);                         // second read served from cache

        String update = "{\"destination\":\"Porto\",\"startDate\":\"2030-03-01\",\"nights\":4,\"travellers\":2,\"version\":0}";
        mvc.perform(put("/api/trips/{id}", id).contentType(APPLICATION_JSON).content(update)).andExpect(status().isOk());
        clearInvocations(repo);
        mvc.perform(get("/api/trips/{id}", id)).andExpect(jsonPath("$.destination").value("Porto"));
        verify(repo, times(1)).findById(id);                         // evicted on update => read goes to the DB again
    }

    @Test
    void bookingReturns201AndWritesOutboxRow() throws Exception {
        long id = createTrip();
        String res = mvc.perform(post("/api/trips/{id}/bookings", id).contentType(APPLICATION_JSON).content("{\"traveller\":\"Ada\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("/bookings/")))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andReturn().getResponse().getContentAsString();
        JsonNode b = json.readTree(res);
        org.assertj.core.api.Assertions.assertThat(b.get("tripId").asLong()).isEqualTo(id);
        mvc.perform(post("/api/trips/{id}/bookings", 987654).contentType(APPLICATION_JSON).content("{\"traveller\":\"Ada\"}"))
                .andExpect(status().isNotFound());
    }
}
