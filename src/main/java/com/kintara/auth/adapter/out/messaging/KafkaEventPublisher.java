package com.kintara.auth.adapter.out.messaging;

import com.kintara.auth.application.port.EventPublisher;
import com.kintara.auth.domain.event.DomainEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.smallrye.mutiny.Uni;
import io.smallrye.reactive.messaging.MutinyEmitter;
import io.smallrye.reactive.messaging.kafka.Record;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.jboss.logging.Logger;

@ApplicationScoped
public class KafkaEventPublisher implements EventPublisher {

    private static final Logger LOG = Logger.getLogger(KafkaEventPublisher.class);

    @Inject
    @Channel("auth-events-out")
    MutinyEmitter<Record<String, String>> emitter;

    @Inject
    ObjectMapper objectMapper;

    @Override
    public Uni<Void> publish(DomainEvent event) {
        try {
            String eventJson = objectMapper.writeValueAsString(event);
            String key = event.getEventType() + "-" + event.getEventId().toString();
            Record<String, String> record = Record.of(key, eventJson);

            return emitter.send(record)
                .onItem().invoke(() -> LOG.infof("Published event: %s", event.getEventType()))
                .onFailure().invoke(throwable -> LOG.errorf("Failed to publish event: %s", throwable.getMessage()));
        } catch (JsonProcessingException e) {
            LOG.errorf("Failed to serialize event: %s", e.getMessage());
            return Uni.createFrom().failure(e);
        }
    }
}