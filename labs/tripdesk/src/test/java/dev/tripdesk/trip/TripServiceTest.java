package dev.tripdesk.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import dev.tripdesk.trip.TripDtos.*;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

/** Plain unit test: no Spring context, repository mocked. */
class TripServiceTest {
    private final TripRepository repo = mock(TripRepository.class);
    private final TripService service = new TripService(repo);

    @Test
    void getThrowsWhenMissing() {
        when(repo.findById(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(7L)).isInstanceOf(TripNotFoundException.class).hasMessageContaining("7");
    }

    @Test
    void createMapsRequestToEntityAndBack() {
        when(repo.save(any(Trip.class))).thenAnswer(inv -> inv.getArgument(0));
        TripResponse r = service.create(new CreateTripRequest("Lisbon", LocalDate.of(2030, 3, 1), 4, 2));
        assertThat(r.destination()).isEqualTo("Lisbon");
        assertThat(r.nights()).isEqualTo(4);
    }

    @Test
    void updateWithStaleVersionIsRejected() {
        Trip trip = spy(new Trip("Lisbon", LocalDate.of(2030, 3, 1), 4, 2));
        when(trip.getVersion()).thenReturn(5L);
        when(repo.findById(1L)).thenReturn(Optional.of(trip));
        var stale = new UpdateTripRequest("Porto", LocalDate.of(2030, 3, 1), 4, 2, 4L);
        assertThatThrownBy(() -> service.update(1L, stale)).isInstanceOf(ObjectOptimisticLockingFailureException.class);
        verify(repo, never()).flush();
    }
}
