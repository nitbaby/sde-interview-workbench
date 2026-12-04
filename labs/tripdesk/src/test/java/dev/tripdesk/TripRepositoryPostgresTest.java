package dev.tripdesk;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tripdesk.trip.Trip;
import dev.tripdesk.trip.TripRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Real Postgres via Testcontainers (Flyway migrations run against it, not H2).
 * SKIPPED automatically when no Docker daemon is reachable.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@ActiveProfiles("test")
class TripRepositoryPostgresTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TripRepository repo;

    @Test
    void persistsAndFindsByDestinationOnPostgres() {
        repo.save(new Trip("Lisbon", LocalDate.of(2030, 3, 1), 4, 2));
        assertThat(repo.findByDestination("Lisbon")).hasSize(1);
        assertThat(repo.findAllWithBookings()).isNotNull();
    }
}
