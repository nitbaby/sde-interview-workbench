package dev.tripdesk.booking;

import java.time.Instant;

/** Domain event (see docs/CAPSTONE.md). eventId is the idempotency key for consumers. */
public record BookingCreated(String eventId, Long tripId, Long bookingId, Instant occurredAt) {}
