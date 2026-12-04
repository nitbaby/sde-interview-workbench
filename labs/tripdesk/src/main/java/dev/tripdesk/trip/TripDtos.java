package dev.tripdesk.trip;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;

public final class TripDtos {
    private TripDtos() {}

    public record CreateTripRequest(
            @NotBlank @Size(max = 80) String destination,
            @NotNull @FutureOrPresent LocalDate startDate,
            @Min(1) @Max(60) int nights,
            @Min(1) @Max(10) int travellers) {}

    /** PUT body: same fields + the version the client last saw (optimistic locking). */
    public record UpdateTripRequest(
            @NotBlank @Size(max = 80) String destination,
            @NotNull @FutureOrPresent LocalDate startDate,
            @Min(1) @Max(60) int nights,
            @Min(1) @Max(10) int travellers,
            @NotNull Long version) {}

    /** Serializable so the redis profile can cache it with the default JDK serializer. */
    public record TripResponse(Long id, String destination, LocalDate startDate, int nights, int travellers, Long version)
            implements Serializable {
        public static TripResponse from(Trip t) {
            return new TripResponse(t.getId(), t.getDestination(), t.getStartDate(), t.getNights(), t.getTravellers(), t.getVersion());
        }
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <T> PageResponse<T> of(Page<T> p) {
            return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }
}
