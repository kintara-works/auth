package com.kintara.auth.domain.model;

import com.kintara.auth.domain.event.AuthenticationFailedEvent;
import com.kintara.auth.domain.event.DomainEvent;
import com.kintara.auth.domain.event.UserAuthenticatedEvent;
import com.kintara.auth.domain.valueobjects.Email;
import com.kintara.auth.domain.valueobjects.HashedPassword;
import com.kintara.auth.domain.valueobjects.PlainPassword;
import com.kintara.auth.domain.valueobjects.UserId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class User {
    private final UserId userId;
    private Email email;
    private HashedPassword password;
    private UserStatus status;
    private UserProfile profile;
    private final List<DomainEvent> domainEvents = new ArrayList<>();
    private final Instant createdAt;
    private Instant updatedAt;
    private Long version;

    private User(UserId userId, Email email, HashedPassword password, UserStatus status, UserProfile profile) {
        this.userId = Objects.requireNonNull(userId, "User ID cannot be null");
        this.email = Objects.requireNonNull(email, "Email cannot be null");
        this.password = Objects.requireNonNull(password, "Password cannot be null");
        this.status = Objects.requireNonNull(status, "Status cannot be null");
        this.profile = profile;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
        this.version = 1L;
    }

    public static User create(UserId userId, Email email, PlainPassword plainPassword) {
        HashedPassword hashedPassword = HashedPassword.fromPlain(plainPassword);
        UserProfile defaultProfile = UserProfile.defaultProfile();
        return new User(userId, email, hashedPassword, UserStatus.PENDING_VERIFICATION, defaultProfile);
    }

    public AuthenticationResult authenticate(PlainPassword candidatePassword) {
        if (status != UserStatus.ACTIVE) {
            publishEvent(new AuthenticationFailedEvent(email, "Account inactive"));
            return AuthenticationResult.failed("Account inactive");
        }

        if (!password.matches(candidatePassword)) {
            publishEvent(new AuthenticationFailedEvent(email, "Invalid password"));
            return AuthenticationResult.failed("Invalid credentials");
        }

        publishEvent(new UserAuthenticatedEvent(userId, Instant.now()));
        this.updatedAt = Instant.now();
        return AuthenticationResult.success(this);
    }

    public void activate() {
        this.status = UserStatus.ACTIVE;
        this.updatedAt = Instant.now();
    }

    public void suspend(String reason) {
        this.status = UserStatus.SUSPENDED;
        this.updatedAt = Instant.now();
    }

    public void updatePassword(PlainPassword newPassword) {
        this.password = HashedPassword.fromPlain(newPassword);
        this.updatedAt = Instant.now();
    }

    public void updateProfile(UserProfile newProfile) {
        this.profile = Objects.requireNonNull(newProfile, "Profile cannot be null");
        this.updatedAt = Instant.now();
    }

    private void publishEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    public List<DomainEvent> getUncommittedEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void markEventsAsCommitted() {
        domainEvents.clear();
    }

    // Getters
    public UserId getUserId() {
        return userId;
    }

    public Email getEmail() {
        return email;
    }

    public HashedPassword getPassword() {
        return password;
    }

    public UserStatus getStatus() {
        return status;
    }

    public UserProfile getProfile() {
        return profile;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}