package com.kintara.auth.adapter.in.rest;

import com.kintara.auth.adapter.in.rest.dto.AuthResponse;
import com.kintara.auth.adapter.in.rest.dto.LoginRequest;
import com.kintara.auth.adapter.in.rest.dto.TokenValidationRequest;
import com.kintara.auth.adapter.in.rest.dto.TokenValidationResponse;
import com.kintara.auth.adapter.in.rest.dto.UserDto;
import com.kintara.auth.application.usecase.AuthenticateUserUseCase;
import com.kintara.auth.application.usecase.AuthenticationCommand;
import com.kintara.auth.application.usecase.DeviceInfo;
import com.kintara.auth.application.usecase.ValidateTokenUseCase;
import com.kintara.auth.application.usecase.TokenValidationCommand;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Authentication", description = "Authentication endpoints")
public class AuthenticationController {

    @Inject
    AuthenticateUserUseCase authenticateUserUseCase;

    @Inject
    ValidateTokenUseCase validateTokenUseCase;

    @POST
    @Path("/login")
    @Operation(summary = "Authenticate user with credentials")
    @APIResponse(responseCode = "200", description = "Authentication successful",
                 content = @Content(schema = @Schema(implementation = AuthResponse.class)))
    @APIResponse(responseCode = "401", description = "Authentication failed")
    @APIResponse(responseCode = "429", description = "Too many requests")
    public Uni<Response> login(@Valid LoginRequest request) {
        DeviceInfo deviceInfo = null;
        if (request.deviceInfo() != null) {
            deviceInfo = new DeviceInfo(
                request.deviceInfo().deviceId(),
                request.deviceInfo().userAgent(),
                request.deviceInfo().ipAddress()
            );
        }

        AuthenticationCommand command = new AuthenticationCommand(
            request.email(),
            request.password(),
            deviceInfo
        );

        return authenticateUserUseCase.authenticate(command)
            .onItem().transform(response -> {
                if (response.success()) {
                    UserDto userDto = new UserDto(
                        response.user().userId(),
                        response.user().email(),
                        response.user().firstName(),
                        response.user().lastName()
                    );
                    AuthResponse authResponse = AuthResponse.success(
                        response.accessToken(),
                        response.refreshToken(),
                        response.expiresIn(),
                        userDto
                    );
                    return Response.ok(authResponse).build();
                } else {
                    AuthResponse errorResponse = AuthResponse.error(response.error());
                    return Response.status(Response.Status.UNAUTHORIZED)
                        .entity(errorResponse)
                        .build();
                }
            })
            .onFailure().recoverWithItem(throwable -> {
                AuthResponse errorResponse = AuthResponse.error("Authentication failed");
                return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(errorResponse)
                    .build();
            });
    }

    @POST
    @Path("/validate")
    @Operation(summary = "Validate JWT token")
    @APIResponse(responseCode = "200", description = "Token validation result")
    public Uni<Response> validateToken(TokenValidationRequest request) {
        TokenValidationCommand command = new TokenValidationCommand(request.token());

        return validateTokenUseCase.validate(command)
            .onItem().transform(response -> {
                if (response.valid()) {
                    return Response.ok(new TokenValidationResponse(
                        true,
                        response.userId(),
                        response.email(),
                        null
                    )).build();
                } else {
                    return Response.ok(new TokenValidationResponse(
                        false,
                        null,
                        null,
                        response.error()
                    )).build();
                }
            });
    }

    @POST
    @Path("/logout")
    @Operation(summary = "Logout and revoke tokens")
    @APIResponse(responseCode = "200", description = "Logout successful")
    public Uni<Response> logout() {
        // Implementation would revoke tokens
        return Uni.createFrom().item(Response.ok().build());
    }
}