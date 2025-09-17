package com.kintara.auth.application.usecase;

import io.smallrye.mutiny.Uni;

public interface AuthenticateUserUseCase {
    Uni<AuthenticationResponse> authenticate(AuthenticationCommand command);
}

