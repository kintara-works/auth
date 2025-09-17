package com.kintara.auth.domain.valueobjects;

import java.util.Objects;
import java.util.regex.Pattern;

public record PlainPassword(String value) {

    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
        "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,128}$"
    );

    public PlainPassword {
        Objects.requireNonNull(value, "Password cannot be null");
        if (value.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters");
        }
        if (value.length() > 128) {
            throw new IllegalArgumentException("Password too long");
        }
        if (!PASSWORD_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character"
            );
        }
    }

    @Override
    public String toString() {
        return "[PROTECTED]";
    }
}