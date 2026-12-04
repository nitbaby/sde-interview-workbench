package dev.tripdesk.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
class PricingClientHappyPathTest {
    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) throws IOException {
        int port;
        try (ServerSocket s = new ServerSocket(0)) { port = s.getLocalPort(); }
        r.add("server.port", () -> port);
        r.add("tripdesk.pricing.base-url", () -> "http://localhost:" + port + "/stub");
        r.add("tripdesk.stub.failure-rate", () -> "0");
    }

    @Autowired PricingClient client;

    @Test
    void returnsRealPriceWhenDependencyIsHealthy() {
        PriceQuote q = client.priceFor("trip-1");
        assertThat(q.degraded()).isFalse();
        assertThat(q.amount()).isNotNull().isPositive();
    }
}
