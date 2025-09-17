package com.kintara.auth.adapter.in.graphql.exception;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.execution.DataFetcherExceptionHandler;
import graphql.execution.DataFetcherExceptionHandlerParameters;
import graphql.execution.DataFetcherExceptionHandlerResult;
import graphql.ErrorType;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Global GraphQL error handler for consistent error responses
 */
@ApplicationScoped
public class GraphQLErrorHandler implements DataFetcherExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GraphQLErrorHandler.class);

    @Override
    public CompletableFuture<DataFetcherExceptionHandlerResult> handleException(
            DataFetcherExceptionHandlerParameters handlerParameters) {

        Throwable exception = handlerParameters.getException();
        logger.error("GraphQL error occurred", exception);

        GraphQLError graphQLError = createGraphQLError(exception);

        DataFetcherExceptionHandlerResult result = DataFetcherExceptionHandlerResult
                .newResult(graphQLError)
                .build();

        return CompletableFuture.completedFuture(result);
    }

    private GraphQLError createGraphQLError(Throwable exception) {
        if (exception instanceof GraphQLAuthenticationException) {
            return GraphqlErrorBuilder.newError()
                    .message(exception.getMessage())
                    .errorType(ErrorType.DataFetchingException)
                    .build();
        }

        if (exception instanceof GraphQLValidationException) {
            return GraphqlErrorBuilder.newError()
                    .message(exception.getMessage())
                    .errorType(ErrorType.DataFetchingException)
                    .build();
        }

        if (exception instanceof ConstraintViolationException) {
            ConstraintViolationException cve = (ConstraintViolationException) exception;
            String message = cve.getConstraintViolations().stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(", "));

            return GraphqlErrorBuilder.newError()
                    .message("Validation failed: " + message)
                    .errorType(ErrorType.DataFetchingException)
                    .build();
        }

        // Default error handling for unexpected exceptions
        return GraphqlErrorBuilder.newError()
                .message("An internal error occurred")
                .errorType(ErrorType.DataFetchingException)
                .build();
    }
}