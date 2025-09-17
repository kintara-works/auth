package com.kintara.auth.domain.model;

import java.util.Objects;

public record UserProfile(String firstName, String lastName, String timezone, String locale) {

    public UserProfile {
        Objects.requireNonNull(firstName, "First name cannot be null");
        Objects.requireNonNull(lastName, "Last name cannot be null");
        if (firstName.trim().isEmpty()) {
            throw new IllegalArgumentException("First name cannot be empty");
        }
        if (lastName.trim().isEmpty()) {
            throw new IllegalArgumentException("Last name cannot be empty");
        }
    }

    public static UserProfile defaultProfile() {
        return new UserProfile("User", "Name", "UTC", "en-US");
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }
}