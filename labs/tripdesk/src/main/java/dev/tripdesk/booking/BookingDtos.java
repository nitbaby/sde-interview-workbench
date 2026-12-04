package dev.tripdesk.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class BookingDtos {
    private BookingDtos() {}

    public record CreateBookingRequest(@NotBlank @Size(max = 80) String traveller) {}

    public record BookingResponse(Long id, Long tripId, String traveller, BookingStatus status, Instant createdAt) {
        public static BookingResponse from(Booking b) {
            return new BookingResponse(b.getId(), b.getTrip().getId(), b.getTraveller(), b.getStatus(), b.getCreatedAt());
        }
    }
}
