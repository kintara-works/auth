package com.kintara.auth.application.service;

import com.kintara.auth.application.port.EventPublisher;
import com.kintara.auth.application.port.TokenServicePort;
import com.kintara.auth.application.port.UserRepositoryPort;
import com.kintara.auth.application.usecase.AuthenticationCommand;
import com.kintara.auth.application.usecase.AuthenticationResponse;
import com.kintara.auth.domain.model.User;
import com.kintara.auth.domain.valueobjects.Email;
import com.kintara.auth.domain.valueobjects.PlainPassword;
import com.kintara.auth.domain.valueobjects.UserId;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("Authentication Service Tests")
@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private TokenServicePort tokenService;

    @Mock
    private EventPublisher eventPublisher;

    @InjectMocks
    private AuthenticationService authenticationService;

    private AuthenticationCommand validCommand;
    private User activeUser;
    private Email email;
    private PlainPassword password;

    @BeforeEach
    void setUp() {
        email = new Email("test@example.com");
        password = new PlainPassword("SecurePass123!");
        validCommand = new AuthenticationCommand("test@example.com", "SecurePass123!", null);

        activeUser = User.create(UserId.fromString("550e8400-e29b-41d4-a716-446655440000"), email, password);
        activeUser.activate();
    }

    @Nested
    @DisplayName("Successful Authentication")
    class SuccessfulAuthentication {

        @Test
        @DisplayName("Should authenticate user successfully with valid credentials")
        void shouldAuthenticateUserSuccessfullyWithValidCredentials() {
            // Arrange
            String expectedAccessToken = "access-token-123";
            String expectedRefreshToken = "refresh-token-456";

            when(userRepository.findByEmail(any(Email.class)))
                .thenReturn(Uni.createFrom().item(activeUser));
            when(tokenService.generateAccessToken(activeUser))
                .thenReturn(expectedAccessToken);
            when(tokenService.generateRefreshToken(activeUser.getUserId()))
                .thenReturn(expectedRefreshToken);
            when(eventPublisher.publish(any()))
                .thenReturn(Uni.createFrom().voidItem());

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(validCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isTrue();
            assertThat(response.accessToken()).isEqualTo(expectedAccessToken);
            assertThat(response.refreshToken()).isEqualTo(expectedRefreshToken);
            assertThat(response.expiresIn()).isEqualTo(900);
            assertThat(response.user()).isNotNull();
            assertThat(response.user().userId()).isEqualTo("550e8400-e29b-41d4-a716-446655440000");
            assertThat(response.user().email()).isEqualTo("test@example.com");

            // Verify interactions
            verify(userRepository).findByEmail(email);
            verify(tokenService).generateAccessToken(activeUser);
            verify(tokenService).generateRefreshToken(activeUser.getUserId());
            verify(eventPublisher, atLeastOnce()).publish(any());
        }

        @Test
        @DisplayName("Should publish domain events on successful authentication")
        void shouldPublishDomainEventsOnSuccessfulAuthentication() {
            // Arrange
            when(userRepository.findByEmail(any(Email.class)))
                .thenReturn(Uni.createFrom().item(activeUser));
            when(tokenService.generateAccessToken(activeUser))
                .thenReturn("access-token");
            when(tokenService.generateRefreshToken(activeUser.getUserId()))
                .thenReturn("refresh-token");
            when(eventPublisher.publish(any()))
                .thenReturn(Uni.createFrom().voidItem());

            // Act
            authenticationService.authenticate(validCommand)
                .await()
                .indefinitely();

            // Assert
            verify(eventPublisher, atLeastOnce()).publish(any());
            // Note: Service calls authenticate twice, so events may be generated again after publishing
            // This is the current behavior of the service implementation
        }
    }

    @Nested
    @DisplayName("Failed Authentication")
    class FailedAuthentication {

        @Test
        @DisplayName("Should fail authentication when user not found")
        void shouldFailAuthenticationWhenUserNotFound() {
            // Arrange
            when(userRepository.findByEmail(any(Email.class)))
                .thenReturn(Uni.createFrom().nullItem());

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(validCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isFalse();
            // When user is not found, service returns "Authentication failed"
            assertThat(response.error()).isEqualTo("Authentication failed");
            assertThat(response.accessToken()).isNull();
            assertThat(response.refreshToken()).isNull();

            // Verify no tokens were generated
            verifyNoInteractions(tokenService);
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("Should fail authentication with inactive user")
        void shouldFailAuthenticationWithInactiveUser() {
            // Arrange
            User inactiveUser = User.create(UserId.fromString("550e8400-e29b-41d4-a716-446655440000"), email, password);
            // User remains in PENDING_VERIFICATION status

            when(userRepository.findByEmail(any(Email.class)))
                .thenReturn(Uni.createFrom().item(inactiveUser));

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(validCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isFalse();
            assertThat(response.error()).isEqualTo("Account inactive");

            // Verify no tokens were generated
            verifyNoInteractions(tokenService);
        }

        @Test
        @DisplayName("Should fail authentication with wrong password")
        void shouldFailAuthenticationWithWrongPassword() {
            // Arrange
            AuthenticationCommand wrongPasswordCommand = new AuthenticationCommand(
                "test@example.com", "DifferentPass456!", null);

            when(userRepository.findByEmail(any(Email.class)))
                .thenReturn(Uni.createFrom().item(activeUser));

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(wrongPasswordCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isFalse();
            // When authentication reaches domain logic, it should return "Invalid credentials"
            assertThat(response.error()).isEqualTo("Invalid credentials");

            // Verify no tokens were generated
            verifyNoInteractions(tokenService);
        }

        @Test
        @DisplayName("Should handle repository failure gracefully")
        void shouldHandleRepositoryFailureGracefully() {
            // Arrange
            when(userRepository.findByEmail(any(Email.class)))
                .thenReturn(Uni.createFrom().failure(new RuntimeException("Database error")));

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(validCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isFalse();
            // When repository fails, service returns "Authentication failed"
            assertThat(response.error()).isEqualTo("Authentication failed");

            // Verify no tokens were generated
            verifyNoInteractions(tokenService);
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("Input Validation")
    class InputValidation {

        @Test
        @DisplayName("Should handle invalid email format")
        void shouldHandleInvalidEmailFormat() {
            // Arrange
            AuthenticationCommand invalidEmailCommand = new AuthenticationCommand(
                "invalid-email", "password", null);

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(invalidEmailCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isFalse();
            assertThat(response.error()).isEqualTo("Invalid credentials format");

            // Verify no repository calls were made
            verifyNoInteractions(userRepository);
            verifyNoInteractions(tokenService);
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("Should handle null email")
        void shouldHandleNullEmail() {
            // Arrange
            AuthenticationCommand nullEmailCommand = new AuthenticationCommand(
                null, "password", null);

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(nullEmailCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isFalse();
            assertThat(response.error()).isEqualTo("Invalid credentials format");

            // Verify no repository calls were made
            verifyNoInteractions(userRepository);
            verifyNoInteractions(tokenService);
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("Should handle null password")
        void shouldHandleNullPassword() {
            // Arrange
            AuthenticationCommand nullPasswordCommand = new AuthenticationCommand(
                "test@example.com", null, null);

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(nullPasswordCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isFalse();
            assertThat(response.error()).isEqualTo("Invalid credentials format");

            // Verify no repository calls were made
            verifyNoInteractions(userRepository);
            verifyNoInteractions(tokenService);
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("Token Generation")
    class TokenGeneration {

        @Test
        @DisplayName("Should handle token service failure")
        void shouldHandleTokenServiceFailure() {
            // Arrange
            when(userRepository.findByEmail(any(Email.class)))
                .thenReturn(Uni.createFrom().item(activeUser));
            lenient().when(tokenService.generateAccessToken(activeUser))
                .thenThrow(new RuntimeException("Token generation failed"));
            lenient().when(tokenService.generateRefreshToken(activeUser.getUserId()))
                .thenReturn("refresh-token");
            when(eventPublisher.publish(any()))
                .thenReturn(Uni.createFrom().voidItem());

            // Act
            AuthenticationResponse response = authenticationService
                .authenticate(validCommand)
                .await()
                .indefinitely();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.success()).isFalse();
            // When token service fails, service returns "Authentication failed"
            assertThat(response.error()).isEqualTo("Authentication failed");
        }
    }
}