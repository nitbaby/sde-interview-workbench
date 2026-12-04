package dev.tripdesk.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import dev.tripdesk.trip.Trip;
import dev.tripdesk.trip.TripRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Day 11: 401 (who are you?) vs 403 (I know you, but no) vs 200, with NO identity provider. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "secure"})
class SecurityTest {
    static final String BODY = "{\"destination\":\"Lisbon\",\"startDate\":\"2030-03-01\",\"nights\":4,\"travellers\":2}";

    @Autowired MockMvc mvc;
    @Autowired TripRepository repo;
    @Value("${tripdesk.security.demo-hmac-secret}") String secret;

    @Test
    void noToken_is401() throws Exception {
        mvc.perform(get("/api/trips")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenWithoutReadScope_is403() throws Exception {
        mvc.perform(get("/api/trips").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void tokenWithReadScope_is200() throws Exception {
        mvc.perform(get("/api/trips").with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_trips.read"))))
                .andExpect(status().isOk());
    }

    @Test
    void writeNeedsWriteScope() throws Exception {
        mvc.perform(post("/api/trips").with(jwt()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/trips").with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_trips.write")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void deleteNeedsAdminRole() throws Exception {
        Long id = repo.save(new Trip("Delete-me", LocalDate.of(2030, 1, 1), 1, 1)).getId();
        var writer = new SimpleGrantedAuthority("SCOPE_trips.write");
        mvc.perform(delete("/api/trips/{id}", id).with(jwt().authorities(writer))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/trips/{id}", id).with(jwt().authorities(writer, new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void healthProbeIsPublic() throws Exception {
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }

    @Test
    void realSignedTokenIsVerifiedBySignature() throws Exception {
        mvc.perform(get("/api/trips").header("Authorization", "Bearer " + token(secret, "trips.read")))
                .andExpect(status().isOk());
        String wrongKey = "another-demo-secret-another-demo-secret-0123456789";
        mvc.perform(get("/api/trips").header("Authorization", "Bearer " + token(wrongKey, "trips.read")))
                .andExpect(status().isUnauthorized());
    }

    private static String token(String key, String scope) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder().subject("tester").claim("scope", scope)
                .expirationTime(Date.from(Instant.now().plusSeconds(300))).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(key.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }
}
