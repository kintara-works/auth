package com.kintara.auth.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthResponse(
    String accessToken,
    String refreshToken,
    Integer expiresIn,
    String tokenType,
    UserDto user,
    String error
) {
    public static AuthResponse success(String accessToken, String refreshToken, int expiresIn, UserDto user) {
        return new AuthResponse(accessToken, refreshToken, expiresIn, "Bearer", user, null);
    }

    public static AuthResponse error(String error) {
        return new AuthResponse(null, null, null, null, null, error);
    }
}

