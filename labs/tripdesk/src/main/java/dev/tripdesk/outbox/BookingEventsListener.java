package dev.tripdesk.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.tripdesk.booking.BookingCreated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Kafka consumer (profile `kafka`). Offsets are committed after the listener returns => at-least-once + dedupe. */
@Component
@Profile("kafka")
public class BookingEventsListener {
    private static final Logger log = LoggerFactory.getLogger(BookingEventsListener.class);

    private final IdempotentConsumer idempotent;
    private final ObjectMapper json;

    public BookingEventsListener(IdempotentConsumer idempotent, ObjectMapper json) {
        this.idempotent = idempotent;
        this.json = json;
    }

    @KafkaListener(topics = "bookings.created", groupId = "notifications")
    void on(String payload) throws JsonProcessingException {
        BookingCreated e = json.readValue(payload, BookingCreated.class);
        boolean ran = idempotent.handleOnce(e.eventId(), () -> log.info("Sending confirmation for booking {}", e.bookingId()));
        if (!ran) log.info("Duplicate event {} ignored", e.eventId());
    }
}
