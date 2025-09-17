package com.kintara.auth.application.port;

import com.kintara.auth.domain.event.DomainEvent;
import io.smallrye.mutiny.Uni;

public interface EventPublisher {
    Uni<Void> publish(DomainEvent event);
}