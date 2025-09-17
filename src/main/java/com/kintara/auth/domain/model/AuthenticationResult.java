package com.kintara.auth.domain.model;

public class AuthenticationResult {
    private final boolean success;
    private final User user;
    private final String errorMessage;

    private AuthenticationResult(boolean success, User user, String errorMessage) {
        this.success = success;
        this.user = user;
        this.errorMessage = errorMessage;
    }

    public static AuthenticationResult success(User user) {
        return new AuthenticationResult(true, user, null);
    }

    public static AuthenticationResult failed(String errorMessage) {
        return new AuthenticationResult(false, null, errorMessage);
    }

    public boolean isSuccess() {
        return success;
    }

    public User getUser() {
        return user;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}