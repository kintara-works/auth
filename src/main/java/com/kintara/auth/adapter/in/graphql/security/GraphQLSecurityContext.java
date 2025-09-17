package com.kintara.auth.adapter.in.graphql.security;

import jakarta.ws.rs.core.SecurityContext;
import java.security.Principal;

/**
 * GraphQL security context for handling authenticated requests
 */
public class GraphQLSecurityContext implements SecurityContext {

    private final String userId;
    private final String email;
    private final boolean secure;

    public GraphQLSecurityContext(String userId, String email, boolean secure) {
        this.userId = userId;
        this.email = email;
        this.secure = secure;
    }

    @Override
    public Principal getUserPrincipal() {
        return () -> userId;
    }

    @Override
    public boolean isUserInRole(String role) {
        // For now, we don't implement role-based access control
        // This can be extended later to support different user roles
        return true;
    }

    @Override
    public boolean isSecure() {
        return secure;
    }

    @Override
    public String getAuthenticationScheme() {
        return "Bearer";
    }

    public String getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }
}