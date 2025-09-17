package com.kintara.auth.adapter.in.graphql.exception;

import io.smallrye.graphql.api.ErrorCode;
import org.eclipse.microprofile.graphql.GraphQLException;

/**
 * GraphQL exception for authentication-related errors
 */
@ErrorCode("AUTHENTICATION_ERROR")
public class GraphQLAuthenticationException extends GraphQLException {

    public GraphQLAuthenticationException(String message) {
        super(message);
    }

    public GraphQLAuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}