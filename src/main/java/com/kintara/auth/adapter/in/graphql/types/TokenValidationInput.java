package com.kintara.auth.adapter.in.graphql.types;

import jakarta.validation.constraints.NotBlank;
import org.eclipse.microprofile.graphql.Input;
import org.eclipse.microprofile.graphql.Name;

/**
 * GraphQL input type for token validation
 */
@Input("TokenValidationInput")
@Name("TokenValidationInput")
public class TokenValidationInput {

    @NotBlank(message = "Token is required")
    private String token;

    public TokenValidationInput() {}

    public TokenValidationInput(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}