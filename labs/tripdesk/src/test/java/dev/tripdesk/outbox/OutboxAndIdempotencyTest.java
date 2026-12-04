package dev.tripdesk.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import dev.tripdesk.booking.BookingDtos.CreateBookingRequest;
import dev.tripdesk.booking.BookingService;
import dev.tripdesk.trip.TripDtos.CreateTripRequest;
import dev.tripdesk.trip.TripService;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test") // relay scheduler is off; we drive relayOnce() by hand
class OutboxAndIdempotencyTest {
    @Autowired TripService trips;
    @Autowired BookingService bookings;
    @Autowired OutboxRelay relay;
    @Autowired OutboxRepository outbox;
    @Autowired IdempotentConsumer consumer;
    @MockitoBean EventPublisher publisher;

    @Test
    void bookingWritesOutboxRowThenRelayPublishesOnce() {
        long tripId = trips.create(new CreateTripRequest("Lisbon", LocalDate.of(2030, 3, 1), 4, 2)).id();
        relay.relayOnce();                                  // drain anything left by other tests
        clearInvocations(publisher);

        bookings.create(tripId, new CreateBookingRequest("Ada"));
        assertThat(outbox.countByPublishedAtIsNull()).isEqualTo(1);

        assertThat(relay.relayOnce()).isEqualTo(1);
        verify(publisher).publish(eq("bookings.created"), eq(String.valueOf(tripId)), contains("\"tripId\":" + tripId));
        assertThat(outbox.countByPublishedAtIsNull()).isZero();
        assertThat(relay.relayOnce()).isZero();             // nothing re-published
    }

    @Test
    void failedPublishLeavesRowForRetry() {
        long tripId = trips.create(new CreateTripRequest("Lisbon", LocalDate.of(2030, 3, 1), 4, 2)).id();
        relay.relayOnce();
        bookings.create(tripId, new CreateBookingRequest("Ada"));
        doThrow(new IllegalStateException("broker down")).when(publisher).publish(anyString(), anyString(), anyString());

        assertThat(relay.relayOnce()).isZero();
        assertThat(outbox.countByPublishedAtIsNull()).isEqualTo(1);   // still pending: at-least-once

        doNothing().when(publisher).publish(anyString(), anyString(), anyString());
        assertThat(relay.relayOnce()).isEqualTo(1);
    }

    @Test
    void duplicateDeliveryRunsSideEffectOnce() {
        String eventId = UUID.randomUUID().toString();
        AtomicInteger emailsSent = new AtomicInteger();
        assertThat(consumer.handleOnce(eventId, emailsSent::incrementAndGet)).isTrue();
        assertThat(consumer.handleOnce(eventId, emailsSent::incrementAndGet)).isFalse();   // redelivery
        assertThat(emailsSent).hasValue(1);
    }
}
