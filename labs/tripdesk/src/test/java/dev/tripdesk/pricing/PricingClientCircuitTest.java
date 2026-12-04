package dev.tripdesk.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The stub fails 100% of the time here (deterministic), so the breaker must open and the fallback must answer. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
class PricingClientCircuitTest {
    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) throws IOException {
        int port;
        try (ServerSocket s = new ServerSocket(0)) { port = s.getLocalPort(); }
        r.add("server.port", () -> port);
        r.add("tripdesk.pricing.base-url", () -> "http://localhost:" + port + "/stub");
        r.add("tripdesk.stub.failure-rate", () -> "1.0");
        r.add("resilience4j.retry.instances.pricing.waitDuration", () -> "10ms");
    }

    @Autowired PricingClient client;
    @Autowired CircuitBreakerRegistry registry;

    @Test
    void circuitOpensAfterRepeatedFailuresAndFallbackAnswers() {
        CircuitBreaker cb = registry.circuitBreaker("pricing");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);

        // minimumNumberOfCalls=5, failure rate 100% > 50%  => OPEN once 5 attempts were recorded (retries count as attempts)
        for (int i = 0; i < 4; i++) {
            PriceQuote q = client.priceFor("trip-1");
            assertThat(q.degraded()).isTrue();      // fallback, not an exception
            assertThat(q.amount()).isNull();
        }
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        long notPermittedBefore = cb.getMetrics().getNumberOfNotPermittedCalls();
        PriceQuote fastFail = client.priceFor("trip-1");   // open: rejected locally, no HTTP call, no retries
        assertThat(fastFail.degraded()).isTrue();
        assertThat(cb.getMetrics().getNumberOfNotPermittedCalls()).isEqualTo(notPermittedBefore + 1);
    }
}
