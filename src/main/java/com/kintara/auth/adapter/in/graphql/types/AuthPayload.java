package com.kintara.auth.adapter.in.graphql.types;

import org.eclipse.microprofile.graphql.Type;
import org.eclipse.microprofile.graphql.Name;
import org.eclipse.microprofile.graphql.Description;

/**
 * GraphQL payload type for authentication responses
 */
@Type("AuthPayload")
@Name("AuthPayload")
@Description("Authentication response payload containing tokens and user information")
public class AuthPayload {

    private boolean success;
    private String accessToken;
    private String refreshToken;
    private Integer expiresIn;
    private String tokenType;
    private UserType user;
    private String error;

    public AuthPayload() {}

    public AuthPayload(boolean success, String accessToken, String refreshToken,
                      Integer expiresIn, String tokenType, UserType user, String error) {
        this.success = success;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.tokenType = tokenType;
        this.user = user;
        this.error = error;
    }

    public static AuthPayload success(String accessToken, String refreshToken,
                                    int expiresIn, UserType user) {
        return new AuthPayload(true, accessToken, refreshToken, expiresIn, "Bearer", user, null);
    }

    public static AuthPayload error(String error) {
        return new AuthPayload(false, null, null, null, null, null, error);
    }

    @Description("Whether the authentication was successful")
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    @Description("JWT access token for API authentication")
    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    @Description("JWT refresh token for obtaining new access tokens")
    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    @Description("Token expiration time in seconds")
    public Integer getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(Integer expiresIn) {
        this.expiresIn = expiresIn;
    }

    @Description("Token type (typically 'Bearer')")
    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    @Description("Authenticated user information")
    public UserType getUser() {
        return user;
    }

    public void setUser(UserType user) {
        this.user = user;
    }

    @Description("Error message if authentication failed")
    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}