package com.kintara.auth.application.usecase;

public record AuthenticationResponse(
    boolean success,
    String accessToken,
    String refreshToken,
    int expiresIn,
    UserInfo user,
    String error
) {
    public static AuthenticationResponse success(String accessToken, String refreshToken, int expiresIn, UserInfo user) {
        return new AuthenticationResponse(true, accessToken, refreshToken, expiresIn, user, null);
    }

    public static AuthenticationResponse failed(String error) {
        return new AuthenticationResponse(false, null, null, 0, null, error);
    }
}