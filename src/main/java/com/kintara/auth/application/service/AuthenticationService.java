package com.kintara.auth.application.service;

import com.kintara.auth.application.port.EventPublisher;
import com.kintara.auth.application.port.TokenServicePort;
import com.kintara.auth.application.port.UserRepositoryPort;
import com.kintara.auth.application.usecase.AuthenticateUserUseCase;
import com.kintara.auth.application.usecase.AuthenticationCommand;
import com.kintara.auth.application.usecase.AuthenticationResponse;
import com.kintara.auth.application.usecase.UserInfo;
import com.kintara.auth.domain.model.AuthenticationResult;
import com.kintara.auth.domain.model.User;
import com.kintara.auth.domain.valueobjects.Email;
import com.kintara.auth.domain.valueobjects.PlainPassword;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class AuthenticationService implements AuthenticateUserUseCase {

    @Inject
    UserRepositoryPort userRepository;

    @Inject
    TokenServicePort tokenService;

    @Inject
    EventPublisher eventPublisher;

    @Override
    public Uni<AuthenticationResponse> authenticate(AuthenticationCommand command) {
        try {
            Email email = new Email(command.email());
            PlainPassword password = new PlainPassword(command.password());

            return userRepository.findByEmail(email)
                .onItem().ifNull().failWith(() -> new RuntimeException("User not found"))
                .onItem().invoke(user -> {
                    AuthenticationResult result = user.authenticate(password);
                    if (result.isSuccess()) {
                        publishDomainEvents(user);
                    }
                })
                .onItem().transform(user -> {
                    AuthenticationResult result = user.authenticate(password);
                    if (result.isSuccess()) {
                        String accessToken = tokenService.generateAccessToken(user);
                        String refreshToken = tokenService.generateRefreshToken(user.getUserId());
                        UserInfo userInfo = new UserInfo(
                            user.getUserId().toString(),
                            user.getEmail().toString(),
                            user.getProfile().firstName(),
                            user.getProfile().lastName()
                        );
                        return AuthenticationResponse.success(accessToken, refreshToken, 900, userInfo);
                    } else {
                        return AuthenticationResponse.failed(result.getErrorMessage());
                    }
                })
                .onFailure().recoverWithItem(throwable ->
                    AuthenticationResponse.failed("Authentication failed")
                );
        } catch (Exception e) {
            return Uni.createFrom().item(AuthenticationResponse.failed("Invalid credentials format"));
        }
    }

    private void publishDomainEvents(User user) {
        user.getUncommittedEvents().forEach(event ->
            eventPublisher.publish(event).subscribe().asCompletionStage()
        );
        user.markEventsAsCommitted();
    }
}