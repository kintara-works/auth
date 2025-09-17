package com.kintara.auth.domain.event;

import com.kintara.auth.domain.valueobjects.UserId;

import java.time.Instant;

public class UserAuthenticatedEvent extends DomainEvent {
    private final UserId userId;
    private final Instant authenticatedAt;

    public UserAuthenticatedEvent(UserId userId, Instant authenticatedAt) {
        super();
        this.userId = userId;
        this.authenticatedAt = authenticatedAt;
    }

    @Override
    public String getEventType() {
        return "USER_AUTHENTICATED";
    }

    public UserId getUserId() {
        return userId;
    }

    public Instant getAuthenticatedAt() {
        return authenticatedAt;
    }
}