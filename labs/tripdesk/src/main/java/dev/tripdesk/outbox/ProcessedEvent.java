package dev.tripdesk.outbox;

import jakarta.persistence.*;
import java.time.Instant;

/** Dedupe table for idempotent consumers: PRIMARY KEY on event_id is the final guard. */
@Entity
@Table(name = "processed_event")
public class ProcessedEvent {
    @Id
    @Column(name = "event_id", length = 64)
    private String eventId;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt = Instant.now();

    protected ProcessedEvent() {}

    public ProcessedEvent(String eventId) { this.eventId = eventId; }

    public String getEventId() { return eventId; }
    public Instant getProcessedAt() { return processedAt; }
}
