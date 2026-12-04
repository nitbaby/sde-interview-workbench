package dev.tripdesk.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxService {
    private final OutboxRepository repo;
    private final ObjectMapper json;

    public OutboxService(OutboxRepository repo, ObjectMapper json) {
        this.repo = repo;
        this.json = json;
    }

    /** MANDATORY: must join the caller's business transaction, otherwise the pattern is pointless. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String aggregateType, String aggregateId, String type, String eventId, Object payload) {
        try {
            repo.save(new OutboxEvent(eventId, aggregateType, aggregateId, type, json.writeValueAsString(payload)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialise event " + type, e);
        }
    }
}
