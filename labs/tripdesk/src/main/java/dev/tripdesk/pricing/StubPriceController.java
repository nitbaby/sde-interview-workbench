package dev.tripdesk.pricing;

import java.math.BigDecimal;
import java.util.Random;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Stand-in for a flaky downstream "pricing service" so the lab runs standalone.
 * tripdesk.stub.failure-rate (default 0.6), tripdesk.stub.seed (reproducible failures), tripdesk.stub.latency-ms.
 */
@RestController
public class StubPriceController {
    private final double failureRate;
    private final long latencyMs;
    private final Random random;

    public StubPriceController(@Value("${tripdesk.stub.failure-rate:0.6}") double failureRate,
                               @Value("${tripdesk.stub.seed:-1}") long seed,
                               @Value("${tripdesk.stub.latency-ms:0}") long latencyMs) {
        this.failureRate = failureRate;
        this.latencyMs = latencyMs;
        this.random = seed >= 0 ? new Random(seed) : new Random();
    }

    @GetMapping("/stub/prices/{id}")
    public BigDecimal price(@PathVariable String id) throws InterruptedException {
        if (latencyMs > 0) Thread.sleep(latencyMs);
        boolean fail;
        synchronized (random) { fail = random.nextDouble() < failureRate; }
        if (fail) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "pricing stub: injected failure");
        return BigDecimal.valueOf(100 + Math.floorMod(id.hashCode(), 900));
    }
}
