package dev.tripdesk.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Default publisher: no broker needed, just logs. Replaced by KafkaEventPublisher in profile `kafka`. */
@Component
@Profile("!kafka")
public class LoggingEventPublisher implements EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Override
    public void publish(String topic, String key, String payload) {
        log.info("PUBLISH topic={} key={} payload={}", topic, key, payload);
    }
}
