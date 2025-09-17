package com.kintara.auth.adapter.in.graphql.exception;

import io.smallrye.graphql.api.ErrorCode;
import org.eclipse.microprofile.graphql.GraphQLException;

/**
 * GraphQL exception for validation-related errors
 */
@ErrorCode("VALIDATION_ERROR")
public class GraphQLValidationException extends GraphQLException {

    public GraphQLValidationException(String message) {
        super(message);
    }

    public GraphQLValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}