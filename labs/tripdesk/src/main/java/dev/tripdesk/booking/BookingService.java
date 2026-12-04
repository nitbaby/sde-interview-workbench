package dev.tripdesk.booking;

import dev.tripdesk.booking.BookingDtos.*;
import dev.tripdesk.metrics.BookingMetrics;
import dev.tripdesk.outbox.OutboxService;
import dev.tripdesk.trip.Trip;
import dev.tripdesk.trip.TripNotFoundException;
import dev.tripdesk.trip.TripRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
    private final TripRepository trips;
    private final BookingRepository bookings;
    private final OutboxService outbox;
    private final BookingMetrics metrics;

    public BookingService(TripRepository trips, BookingRepository bookings, OutboxService outbox, BookingMetrics metrics) {
        this.trips = trips;
        this.bookings = bookings;
        this.outbox = outbox;
        this.metrics = metrics;
    }

    /**
     * Business row + outbox row in ONE transaction: the dual-write problem solved.
     * No remote call happens inside this transaction.
     */
    @Transactional
    public BookingResponse create(Long tripId, CreateBookingRequest req) {
        Trip trip = trips.findById(tripId).orElseThrow(() -> new TripNotFoundException(tripId));
        Booking b = bookings.save(newBooking(trip, req.traveller()));
        BookingCreated event = new BookingCreated(UUID.randomUUID().toString(), trip.getId(), b.getId(), Instant.now());
        outbox.record("Booking", String.valueOf(trip.getId()), "BookingCreated", event.eventId(), event);
        metrics.bookingCreated();
        return BookingResponse.from(b);
    }

    private static Booking newBooking(Trip trip, String traveller) {
        Booking b = new Booking(traveller);
        b.setTrip(trip);
        return b;
    }
}
