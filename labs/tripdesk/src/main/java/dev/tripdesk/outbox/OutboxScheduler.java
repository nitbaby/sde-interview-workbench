package dev.tripdesk.outbox;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "tripdesk.outbox.relay-enabled", havingValue = "true", matchIfMissing = true)
public class OutboxScheduler {
    private final OutboxRelay relay;

    public OutboxScheduler(OutboxRelay relay) { this.relay = relay; }

    @Scheduled(fixedDelayString = "${tripdesk.outbox.poll-interval-ms:2000}")
    void poll() { relay.relayOnce(); }
}
