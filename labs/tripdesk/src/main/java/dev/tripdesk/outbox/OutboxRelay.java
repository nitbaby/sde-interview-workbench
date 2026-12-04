package dev.tripdesk.outbox;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Polling relay: reads unpublished outbox rows in id order and publishes them.
 * Delivery is AT-LEAST-ONCE (a crash between publish and mark re-publishes), hence idempotent consumers.
 */
@Service
public class OutboxRelay {
    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final Map<String, String> TOPICS = Map.of("BookingCreated", "bookings.created");

    private final OutboxRepository repo;
    private final EventPublisher publisher;

    public OutboxRelay(OutboxRepository repo, EventPublisher publisher) {
        this.repo = repo;
        this.publisher = publisher;
    }

    /** @return number of events published in this pass */
    public int relayOnce() {
        List<OutboxEvent> batch = repo.findTop50ByPublishedAtIsNullOrderByIdAsc();
        int published = 0;
        for (OutboxEvent e : batch) {
            try {
                publisher.publish(TOPICS.getOrDefault(e.getType(), "tripdesk.events"), e.getAggregateId(), e.getPayload());
                e.markPublished();
                repo.save(e);
                published++;
            } catch (RuntimeException ex) {
                log.warn("Outbox publish failed for {} (will retry): {}", e.getEventId(), ex.getMessage());
                break; // keep ordering: stop at the first failure
            }
        }
        return published;
    }
}
