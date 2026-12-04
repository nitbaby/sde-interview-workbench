package dev.tripdesk.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitFilterTest {
    final RateLimitFilter filter = new RateLimitFilter(new InMemoryTokenBucketLimiter(Clock.systemUTC(), 2, 0.001));

    MockHttpServletResponse hit(String uri, String apiKey) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", uri);
        req.setRequestURI(uri);
        if (apiKey != null) req.addHeader("X-Api-Key", apiKey);
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, new MockFilterChain());
        return res;
    }

    @Test
    void returns429WithRetryAfterWhenBucketEmpty() throws Exception {
        assertThat(hit("/api/trips", "k1").getStatus()).isEqualTo(200);
        assertThat(hit("/api/trips", "k1").getStatus()).isEqualTo(200);
        MockHttpServletResponse third = hit("/api/trips", "k1");
        assertThat(third.getStatus()).isEqualTo(429);
        assertThat(third.getHeader("Retry-After")).isNotBlank();
        assertThat(third.getContentType()).contains("application/problem+json");
        assertThat(hit("/api/trips", "k2").getStatus()).isEqualTo(200);   // other caller unaffected
    }

    @Test
    void ignoresNonApiPaths() throws Exception {
        for (int i = 0; i < 10; i++) assertThat(hit("/actuator/health", "k1").getStatus()).isEqualTo(200);
    }
}
