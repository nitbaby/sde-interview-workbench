package dev.tripdesk.booking;

import dev.tripdesk.booking.BookingDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/trips/{tripId}/bookings")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@PathVariable Long tripId, @Valid @RequestBody CreateBookingRequest req,
                                                  UriComponentsBuilder uri) {
        BookingResponse b = service.create(tripId, req);
        return ResponseEntity.created(uri.path("/api/trips/{t}/bookings/{b}").build(tripId, b.id())).body(b);
    }
}
