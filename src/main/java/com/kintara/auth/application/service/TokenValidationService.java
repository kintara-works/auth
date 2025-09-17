package com.kintara.auth.application.service;

import com.kintara.auth.application.port.TokenServicePort;
import com.kintara.auth.application.port.TokenValidationResult;
import com.kintara.auth.application.port.UserRepositoryPort;
import com.kintara.auth.application.usecase.TokenValidationCommand;
import com.kintara.auth.application.usecase.TokenValidationResponse;
import com.kintara.auth.application.usecase.ValidateTokenUseCase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class TokenValidationService implements ValidateTokenUseCase {

    @Inject
    TokenServicePort tokenService;

    @Inject
    UserRepositoryPort userRepository;

    @Override
    public Uni<TokenValidationResponse> validate(TokenValidationCommand command) {
        try {
            TokenValidationResult result = tokenService.validateToken(command.token());

            if (!result.valid()) {
                return Uni.createFrom().item(TokenValidationResponse.invalid(result.error()));
            }

            return userRepository.findById(result.userId())
                .onItem().ifNull().failWith(() -> new RuntimeException("User not found"))
                .onItem().transform(user -> TokenValidationResponse.valid(
                    user.getUserId().toString(),
                    user.getEmail().toString()
                ))
                .onFailure().recoverWithItem(throwable ->
                    TokenValidationResponse.invalid("Token validation failed")
                );
        } catch (Exception e) {
            return Uni.createFrom().item(TokenValidationResponse.invalid("Invalid token format"));
        }
    }
}