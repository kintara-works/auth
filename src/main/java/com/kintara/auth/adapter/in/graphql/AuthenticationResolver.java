package com.kintara.auth.adapter.in.graphql;

import com.kintara.auth.adapter.in.graphql.types.*;
import com.kintara.auth.application.usecase.AuthenticateUserUseCase;
import com.kintara.auth.application.usecase.AuthenticationCommand;
import com.kintara.auth.application.usecase.DeviceInfo;
import com.kintara.auth.application.usecase.ValidateTokenUseCase;
import com.kintara.auth.application.usecase.TokenValidationCommand;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import org.eclipse.microprofile.graphql.GraphQLApi;
import org.eclipse.microprofile.graphql.Mutation;
import org.eclipse.microprofile.graphql.Query;
import org.eclipse.microprofile.graphql.Name;
import org.eclipse.microprofile.graphql.Description;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * GraphQL resolver for authentication operations
 */
@GraphQLApi
@Name("Authentication")
@Description("Authentication operations for user login, token validation, and logout")
public class AuthenticationResolver {

    private static final Logger logger = LoggerFactory.getLogger(AuthenticationResolver.class);

    @Inject
    AuthenticateUserUseCase authenticateUserUseCase;

    @Inject
    ValidateTokenUseCase validateTokenUseCase;

    /**
     * Authenticate user with email and password
     */
    @Mutation("login")
    @Description("Authenticate user with email and password, returning access and refresh tokens")
    public Uni<AuthPayload> login(@Valid @Name("input") AuthInput input) {
        logger.debug("GraphQL authentication request for email: {}", input.getEmail());

        // Convert GraphQL input to domain objects
        DeviceInfo deviceInfo = null;
        if (input.getDeviceInfo() != null) {
            deviceInfo = new DeviceInfo(
                input.getDeviceInfo().getDeviceId(),
                input.getDeviceInfo().getUserAgent(),
                input.getDeviceInfo().getIpAddress()
            );
        }

        AuthenticationCommand command = new AuthenticationCommand(
            input.getEmail(),
            input.getPassword(),
            deviceInfo
        );

        return authenticateUserUseCase.authenticate(command)
            .onItem().transform(response -> {
                if (response.success()) {
                    logger.info("GraphQL authentication successful for user: {}", response.user().email());

                    UserType userType = new UserType(
                        response.user().userId(),
                        response.user().email(),
                        response.user().firstName(),
                        response.user().lastName()
                    );

                    return AuthPayload.success(
                        response.accessToken(),
                        response.refreshToken(),
                        response.expiresIn(),
                        userType
                    );
                } else {
                    logger.warn("GraphQL authentication failed for email: {} - {}",
                               input.getEmail(), response.error());
                    return AuthPayload.error(response.error());
                }
            })
            .onFailure().recoverWithItem(throwable -> {
                logger.error("GraphQL authentication error for email: {}", input.getEmail(), throwable);
                return AuthPayload.error("Authentication failed due to internal error");
            });
    }

    /**
     * Validate JWT token
     */
    @Query("validateToken")
    @Description("Validate a JWT token and return user information if valid")
    public Uni<TokenValidationPayload> validateToken(@Valid @Name("input") TokenValidationInput input) {
        logger.debug("GraphQL token validation request");

        TokenValidationCommand command = new TokenValidationCommand(input.getToken());

        return validateTokenUseCase.validate(command)
            .onItem().transform(response -> {
                if (response.valid()) {
                    logger.debug("GraphQL token validation successful for user: {}", response.userId());
                    return TokenValidationPayload.success(response.userId(), response.email());
                } else {
                    logger.warn("GraphQL token validation failed: {}", response.error());
                    return TokenValidationPayload.error(response.error());
                }
            })
            .onFailure().recoverWithItem(throwable -> {
                logger.error("GraphQL token validation error", throwable);
                return TokenValidationPayload.error("Token validation failed due to internal error");
            });
    }

    /**
     * Refresh access token using refresh token
     */
    @Mutation("refreshToken")
    @Description("Refresh an access token using a valid refresh token")
    public Uni<AuthPayload> refreshToken(@Valid @Name("input") RefreshTokenInput input) {
        logger.debug("GraphQL token refresh request");

        // TODO: Implement refresh token use case
        // For now, return a placeholder response
        return Uni.createFrom().item(() -> {
            logger.warn("GraphQL token refresh not yet implemented");
            return AuthPayload.error("Token refresh not implemented yet");
        });
    }

    /**
     * Logout user and revoke tokens
     */
    @Mutation("logout")
    @Description("Logout user and revoke access and refresh tokens")
    public Uni<LogoutPayload> logout() {
        logger.debug("GraphQL logout request");

        // TODO: Implement logout use case with token revocation
        // For now, return a placeholder response
        return Uni.createFrom().item(() -> {
            logger.info("GraphQL logout successful (placeholder implementation)");
            return LogoutPayload.success("Logout successful");
        });
    }

    /**
     * Get current user information from token
     */
    @Query("currentUser")
    @Description("Get current authenticated user information")
    public Uni<UserType> getCurrentUser(@Name("token") String token) {
        logger.debug("GraphQL current user request");

        if (token == null || token.trim().isEmpty()) {
            return Uni.createFrom().nullItem();
        }

        TokenValidationCommand command = new TokenValidationCommand(token);

        return validateTokenUseCase.validate(command)
            .onItem().transform(response -> {
                if (response.valid()) {
                    logger.debug("GraphQL current user query successful for user: {}", response.userId());
                    return new UserType(response.userId(), response.email(), null, null);
                } else {
                    logger.warn("GraphQL current user query failed: {}", response.error());
                    return null;
                }
            })
            .onFailure().recoverWithItem(throwable -> {
                logger.error("GraphQL current user query error", throwable);
                return null;
            });
    }
}