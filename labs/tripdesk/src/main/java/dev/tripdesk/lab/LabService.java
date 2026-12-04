package dev.tripdesk.lab;

import dev.tripdesk.booking.Booking;
import dev.tripdesk.trip.Trip;
import dev.tripdesk.trip.TripRepository;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Day 10 lab: reproduce the N+1 and its fixes, and report how many SQL statements each used. */
@Service
public class LabService {
    public static final String LAB_PREFIX = "LAB-";

    public record LabResult(String strategy, int trips, int bookings, long statementCount, long elapsedMs) {}

    private final TripRepository trips;
    private final Statistics stats;

    public LabService(TripRepository trips, EntityManagerFactory emf) {
        this.trips = trips;
        this.stats = emf.unwrap(SessionFactory.class).getStatistics(); // needs hibernate.generate_statistics=true
    }

    @Transactional
    public int seed(int tripCount, int bookingsPerTrip) {
        trips.deleteByDestinationStartingWith(LAB_PREFIX);
        trips.flush();
        for (int i = 1; i <= tripCount; i++) {
            Trip t = new Trip(LAB_PREFIX + i, LocalDate.now().plusDays(30), 3, 2);
            for (int j = 1; j <= bookingsPerTrip; j++) t.addBooking(new Booking("traveller-" + i + "-" + j));
            trips.save(t);
        }
        return tripCount;
    }

    /** The N+1: 1 query for trips + 1 lazy-load query per trip. */
    @Transactional(readOnly = true)
    public LabResult slow() {
        return measure("slow", trips::findAll);
    }

    @Transactional(readOnly = true)
    public LabResult fastJoinFetch() {
        return measure("fast-join-fetch", trips::findAllWithBookings);
    }

    @Transactional(readOnly = true)
    public LabResult fastEntityGraph() {
        return measure("fast-entity-graph", trips::findAllWithEntityGraph);
    }

    private LabResult measure(String strategy, Supplier<List<Trip>> loader) {
        long before = stats.getPrepareStatementCount();
        long t0 = System.nanoTime();
        List<Trip> all = loader.get();
        int bookings = all.stream().mapToInt(t -> t.getBookings().size()).sum(); // touches the lazy collections
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000;
        // Delta of a global counter: accurate when run alone, approximate under concurrent traffic.
        return new LabResult(strategy, all.size(), bookings, stats.getPrepareStatementCount() - before, elapsedMs);
    }
}
