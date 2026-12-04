package dev.tripdesk.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/** Custom Micrometer counter. Look for `tripdesk_bookings_total` at /actuator/prometheus. */
@Component
public class BookingMetrics {
    private final Counter booked;

    public BookingMetrics(MeterRegistry registry) {
        this.booked = Counter.builder("tripdesk.bookings").tag("channel", "web")
                .description("Bookings created").register(registry);
    }

    public void bookingCreated() { booked.increment(); }

    public double count() { return booked.count(); }
}
