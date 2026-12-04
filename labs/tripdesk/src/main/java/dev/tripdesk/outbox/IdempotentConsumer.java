package dev.tripdesk.outbox;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotent consumer sketch: "have I seen this eventId?" check + the side effect + the marker row
 * all commit in one transaction, so a redelivery is a no-op. (Side effects that are NOT in this DB,
 * e.g. sending e-mail, remain at-least-once: make the downstream call idempotent too.)
 */
@Component
public class IdempotentConsumer {
    private final ProcessedEventRepository processed;

    public IdempotentConsumer(ProcessedEventRepository processed) { this.processed = processed; }

    /** @return true if the action ran, false if the event was a duplicate */
    @Transactional
    public boolean handleOnce(String eventId, Runnable action) {
        if (processed.existsById(eventId)) return false;
        action.run();
        processed.saveAndFlush(new ProcessedEvent(eventId)); // concurrent duplicate => PK violation => tx rolls back
        return true;
    }
}
