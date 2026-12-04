package dev.tripdesk.outbox;

/** Pluggable sink for the outbox relay. Implementations must throw if the broker did not acknowledge. */
public interface EventPublisher {
    void publish(String topic, String key, String payload);
}
