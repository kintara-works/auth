package com.kintara.auth.adapter.in.graphql.types;

import org.eclipse.microprofile.graphql.Type;
import org.eclipse.microprofile.graphql.Name;
import org.eclipse.microprofile.graphql.Description;

/**
 * GraphQL payload type for token validation responses
 */
@Type("TokenValidationPayload")
@Name("TokenValidationPayload")
@Description("Token validation response payload")
public class TokenValidationPayload {

    private boolean valid;
    private String userId;
    private String email;
    private String error;

    public TokenValidationPayload() {}

    public TokenValidationPayload(boolean valid, String userId, String email, String error) {
        this.valid = valid;
        this.userId = userId;
        this.email = email;
        this.error = error;
    }

    public static TokenValidationPayload success(String userId, String email) {
        return new TokenValidationPayload(true, userId, email, null);
    }

    public static TokenValidationPayload error(String error) {
        return new TokenValidationPayload(false, null, null, error);
    }

    @Description("Whether the token is valid")
    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    @Description("User ID from the token (if valid)")
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    @Description("Email from the token (if valid)")
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Description("Error message if validation failed")
    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}