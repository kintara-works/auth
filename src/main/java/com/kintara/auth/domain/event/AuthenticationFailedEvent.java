package com.kintara.auth.domain.event;

import com.kintara.auth.domain.valueobjects.Email;

public class AuthenticationFailedEvent extends DomainEvent {
    private final Email email;
    private final String reason;

    public AuthenticationFailedEvent(Email email, String reason) {
        super();
        this.email = email;
        this.reason = reason;
    }

    @Override
    public String getEventType() {
        return "AUTHENTICATION_FAILED";
    }

    public Email getEmail() {
        return email;
    }

    public String getReason() {
        return reason;
    }
}