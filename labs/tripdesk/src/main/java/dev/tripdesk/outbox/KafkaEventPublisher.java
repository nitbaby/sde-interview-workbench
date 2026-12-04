package dev.tripdesk.outbox;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Active only with --spring.profiles.active=kafka. Needs a broker (see compose.yaml, profile "kafka"). */
@Component
@Profile("kafka")
public class KafkaEventPublisher implements EventPublisher {
    private final KafkaTemplate<String, String> kafka;

    public KafkaEventPublisher(KafkaTemplate<String, String> kafka) { this.kafka = kafka; }

    @Override
    public void publish(String topic, String key, String payload) {
        try {
            // key = aggregate id keeps per-trip ordering; block until acked so the outbox row is only marked after success
            kafka.send(topic, key, payload).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Kafka publish failed", e);
        }
    }
}
