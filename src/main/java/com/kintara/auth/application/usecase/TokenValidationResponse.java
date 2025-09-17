package com.kintara.auth.application.usecase;

public record TokenValidationResponse(
    boolean valid,
    String userId,
    String email,
    String error
) {
    public static TokenValidationResponse valid(String userId, String email) {
        return new TokenValidationResponse(true, userId, email, null);
    }

    public static TokenValidationResponse invalid(String error) {
        return new TokenValidationResponse(false, null, null, error);
    }
}