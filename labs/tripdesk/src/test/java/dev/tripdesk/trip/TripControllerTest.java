package dev.tripdesk.trip;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import dev.tripdesk.security.OpenSecurityConfig;
import dev.tripdesk.trip.TripDtos.TripResponse;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Slice test: only the web layer; TripService is a mock. */
@WebMvcTest(TripController.class)
@Import(OpenSecurityConfig.class)
class TripControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean TripService service;

    @Test
    void rejectsInvalidRequestWith422AndErrorsMap() throws Exception {
        mvc.perform(post("/api/trips").contentType(APPLICATION_JSON)
                        .content("{\"destination\":\"\",\"nights\":0,\"travellers\":99}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.errors.destination").exists())
                .andExpect(jsonPath("$.errors.startDate").exists())
                .andExpect(jsonPath("$.errors.nights").exists())
                .andExpect(jsonPath("$.errors.travellers").exists());
    }

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        when(service.create(any())).thenReturn(new TripResponse(42L, "Lisbon", LocalDate.of(2030, 3, 1), 4, 2, 0L));
        mvc.perform(post("/api/trips").contentType(APPLICATION_JSON)
                        .content("{\"destination\":\"Lisbon\",\"startDate\":\"2030-03-01\",\"nights\":4,\"travellers\":2}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/trips/42"))
                .andExpect(jsonPath("$.id").value(42));
    }

    @Test
    void missingTripIs404ProblemJson() throws Exception {
        when(service.get(999L)).thenThrow(new TripNotFoundException(999L));
        mvc.perform(get("/api/trips/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Trip not found"));
    }

    @Test
    void malformedJsonIs400ProblemJson() throws Exception {
        mvc.perform(post("/api/trips").contentType(APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }
}
