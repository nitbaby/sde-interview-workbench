package dev.tripdesk.pricing;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Day 13: the order of defence.
 *   timeouts (connect + read, on the HTTP client)  ->  retry (outermost aspect, with backoff)
 *   ->  circuit breaker  ->  fallback (on the outermost annotation).
 * Resilience4j aspect order is Retry( CircuitBreaker( ... ) ), so every retry attempt is recorded by the breaker,
 * and once the breaker is OPEN a call fails fast with CallNotPermittedException, which is configured as
 * NOT retryable (see application.yml) so an open circuit costs zero retries.
 */
@Service
public class PricingClient {
    private static final Logger log = LoggerFactory.getLogger(PricingClient.class);

    private final RestClient http;

    public PricingClient(RestClient.Builder builder, PricingProps props) {
        HttpClient jdk = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(props.connectTimeoutMs())).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofMillis(props.readTimeoutMs()));
        this.http = builder.baseUrl(props.baseUrl()).requestFactory(factory).build();
    }

    @Retry(name = "pricing", fallbackMethod = "unavailable")
    @CircuitBreaker(name = "pricing")
    public PriceQuote priceFor(String tripId) {
        BigDecimal amount = http.get().uri("/prices/{id}", tripId).retrieve().body(BigDecimal.class);
        return new PriceQuote(tripId, amount, false);
    }

    @SuppressWarnings("unused") // invoked reflectively by Resilience4j
    private PriceQuote unavailable(String tripId, Throwable t) {
        log.warn("Pricing unavailable for trip {} ({}: {})", tripId, t.getClass().getSimpleName(), t.getMessage());
        return new PriceQuote(tripId, null, true);
    }
}
