package dev.tripdesk.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class BookingMetricsTest {
    @Test
    void counterIncrementsAndIsTagged() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        BookingMetrics m = new BookingMetrics(registry);
        m.bookingCreated();
        m.bookingCreated();
        assertThat(registry.get("tripdesk.bookings").tag("channel", "web").counter().count()).isEqualTo(2.0);
    }
}
