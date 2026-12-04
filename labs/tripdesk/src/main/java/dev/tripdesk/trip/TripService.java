package dev.tripdesk.trip;

import dev.tripdesk.trip.TripDtos.*;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TripService {
    public static final String CACHE = "trips";

    private final TripRepository repo;

    public TripService(TripRepository repo) { this.repo = repo; }

    @Transactional
    public TripResponse create(CreateTripRequest r) {
        return TripResponse.from(repo.save(new Trip(r.destination(), r.startDate(), r.nights(), r.travellers())));
    }

    /**
     * Cache-aside via Spring Cache (Caffeine by default, Redis in the `redis` profile).
     * Not-found throws, so negative results are NOT cached (penetration is a known gap, see README).
     */
    @Cacheable(cacheNames = CACHE, key = "#id")
    @Transactional(readOnly = true)
    public TripResponse get(Long id) {
        return repo.findById(id).map(TripResponse::from).orElseThrow(() -> new TripNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<TripResponse> search(String destination, Pageable pageable) {
        Page<Trip> page = (destination == null || destination.isBlank())
                ? repo.findAll(pageable)
                : repo.findByDestinationContainingIgnoreCase(destination, pageable);
        return page.map(TripResponse::from);
    }

    @CacheEvict(cacheNames = CACHE, key = "#id")
    @Transactional
    public TripResponse update(Long id, UpdateTripRequest r) {
        Trip t = repo.findById(id).orElseThrow(() -> new TripNotFoundException(id));
        if (!t.getVersion().equals(r.version())) {
            // Client edited a stale copy: same outcome as Hibernate's own check -> 409.
            throw new ObjectOptimisticLockingFailureException(Trip.class, id);
        }
        t.setDestination(r.destination());
        t.setStartDate(r.startDate());
        t.setNights(r.nights());
        t.setTravellers(r.travellers());
        repo.flush(); // surface a concurrent-update conflict (version mismatch in SQL) here, inside the method
        return TripResponse.from(t);
    }

    /** Only effective when method security is on (profile `secure`). */
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(cacheNames = CACHE, key = "#id")
    @Transactional
    public void delete(Long id) {
        if (!repo.existsById(id)) throw new TripNotFoundException(id);
        repo.deleteById(id);
    }
}
