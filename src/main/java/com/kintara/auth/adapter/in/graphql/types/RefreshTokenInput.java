package com.kintara.auth.adapter.in.graphql.types;

import jakarta.validation.constraints.NotBlank;
import org.eclipse.microprofile.graphql.Input;
import org.eclipse.microprofile.graphql.Name;

/**
 * GraphQL input type for token refresh
 */
@Input("RefreshTokenInput")
@Name("RefreshTokenInput")
public class RefreshTokenInput {

    @NotBlank(message = "Refresh token is required")
    private String refreshToken;

    public RefreshTokenInput() {}

    public RefreshTokenInput(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}