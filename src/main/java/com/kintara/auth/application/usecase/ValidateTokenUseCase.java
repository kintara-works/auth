package com.kintara.auth.application.usecase;

import io.smallrye.mutiny.Uni;

public interface ValidateTokenUseCase {
    Uni<TokenValidationResponse> validate(TokenValidationCommand command);
}