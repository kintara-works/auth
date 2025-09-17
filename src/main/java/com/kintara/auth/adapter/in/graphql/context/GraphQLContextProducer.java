package com.kintara.auth.adapter.in.graphql.context;

import com.kintara.auth.adapter.in.graphql.security.GraphQLSecurityContext;
import com.kintara.auth.application.usecase.ValidateTokenUseCase;
import com.kintara.auth.application.usecase.TokenValidationCommand;
import io.smallrye.graphql.api.Context;
import graphql.schema.DataFetchingEnvironment;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import io.vertx.ext.web.RoutingContext;
import jakarta.ws.rs.core.HttpHeaders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * GraphQL context producer for handling authentication and request context
 */
@RequestScoped
public class GraphQLContextProducer {

    private static final Logger logger = LoggerFactory.getLogger(GraphQLContextProducer.class);
    private static final String BEARER_PREFIX = "Bearer ";

    @Inject
    ValidateTokenUseCase validateTokenUseCase;

    private GraphQLSecurityContext securityContext;

    /**
     * Extract authentication information from request headers
     */
    public GraphQLSecurityContext getSecurityContext(Context context) {
        if (securityContext != null) {
            return securityContext;
        }

        try {
            // Try to unwrap to DataFetchingEnvironment to access HTTP context
            DataFetchingEnvironment dfe = context.unwrap(DataFetchingEnvironment.class);
            if (dfe != null && dfe.getContext() instanceof RoutingContext) {
                RoutingContext routingContext = (RoutingContext) dfe.getContext();
                String authorizationHeader = routingContext.request().getHeader(HttpHeaders.AUTHORIZATION);

                if (authorizationHeader != null && authorizationHeader.startsWith(BEARER_PREFIX)) {
                    String token = authorizationHeader.substring(BEARER_PREFIX.length());

                    TokenValidationCommand command = new TokenValidationCommand(token);

                    // Blocking call for context setup - this should be fast
                    var validationResult = validateTokenUseCase.validate(command)
                            .await().indefinitely();

                    if (validationResult.valid()) {
                        securityContext = new GraphQLSecurityContext(
                                validationResult.userId(),
                                validationResult.email(),
                                true
                        );
                        logger.debug("GraphQL security context created for user: {}",
                                   validationResult.userId());
                    } else {
                        logger.debug("Invalid token provided in GraphQL request");
                        securityContext = createAnonymousContext();
                    }
                } else {
                    logger.debug("No authorization header found in GraphQL request");
                    securityContext = createAnonymousContext();
                }
            } else {
                logger.debug("Unable to access HTTP request from GraphQL context");
                securityContext = createAnonymousContext();
            }
        } catch (Exception e) {
            logger.error("Error creating GraphQL security context", e);
            securityContext = createAnonymousContext();
        }

        return securityContext;
    }

    private GraphQLSecurityContext createAnonymousContext() {
        return new GraphQLSecurityContext(null, null, false);
    }

    /**
     * Check if the current context represents an authenticated user
     */
    public boolean isAuthenticated(Context context) {
        GraphQLSecurityContext ctx = getSecurityContext(context);
        return ctx.getUserId() != null;
    }

    /**
     * Get the current user ID from the security context
     */
    public String getCurrentUserId(Context context) {
        GraphQLSecurityContext ctx = getSecurityContext(context);
        return ctx.getUserId();
    }

    /**
     * Get the current user email from the security context
     */
    public String getCurrentUserEmail(Context context) {
        GraphQLSecurityContext ctx = getSecurityContext(context);
        return ctx.getEmail();
    }
}