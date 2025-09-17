package com.kintara.auth.application.port;

import com.kintara.auth.domain.valueobjects.UserId;

public record TokenValidationResult(boolean valid, UserId userId, String error) {
    public static TokenValidationResult valid(UserId userId) {
        return new TokenValidationResult(true, userId, null);
    }

    public static TokenValidationResult invalid(String error) {
        return new TokenValidationResult(false, null, error);
    }
}