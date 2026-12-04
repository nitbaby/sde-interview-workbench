package dev.tripdesk.trip;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TripRepository extends JpaRepository<Trip, Long> {

    Page<Trip> findByDestinationContainingIgnoreCase(String destination, Pageable pageable);

    List<Trip> findByDestination(String destination);

    /** Fix #1: JPQL fetch join (one SQL statement with a join). */
    @Query("select distinct t from Trip t join fetch t.bookings")
    List<Trip> findAllWithBookings();

    /** Fix #2: entity graph (same effect, declarative; left join so trips without bookings survive). */
    @EntityGraph(attributePaths = "bookings")
    @Query("select t from Trip t")
    List<Trip> findAllWithEntityGraph();

    void deleteByDestinationStartingWith(String prefix);
}
