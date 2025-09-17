package com.kintara.auth.domain.model;

import com.kintara.auth.domain.event.AuthenticationFailedEvent;
import com.kintara.auth.domain.event.UserAuthenticatedEvent;
import com.kintara.auth.domain.valueobjects.Email;
import com.kintara.auth.domain.valueobjects.PlainPassword;
import com.kintara.auth.domain.valueobjects.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("User Domain Model Tests")
class UserTest {

    private UserId userId;
    private Email email;
    private PlainPassword password;

    @BeforeEach
    void setUp() {
        userId = UserId.fromString("550e8400-e29b-41d4-a716-446655440000");
        email = new Email("test@example.com");
        password = new PlainPassword("SecurePass123!");
    }

    @Nested
    @DisplayName("User Creation")
    class UserCreation {

        @Test
        @DisplayName("Should create user with valid parameters")
        void shouldCreateUserWithValidParameters() {
            // Act
            User user = User.create(userId, email, password);

            // Assert
            assertThat(user).isNotNull();
            assertThat(user.getUserId()).isEqualTo(userId);
            assertThat(user.getEmail()).isEqualTo(email);
            assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING_VERIFICATION);
            assertThat(user.getCreatedAt()).isNotNull();
            assertThat(user.getUpdatedAt()).isNotNull();
            assertThat(user.getProfile()).isNotNull();
            assertThat(user.getVersion()).isEqualTo(1L);
        }

        @Test
        @DisplayName("Should throw exception when userId is null")
        void shouldThrowExceptionWhenUserIdIsNull() {
            // Act & Assert
            assertThatThrownBy(() -> User.create(null, email, password))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("User ID cannot be null");
        }

        @Test
        @DisplayName("Should throw exception when email is null")
        void shouldThrowExceptionWhenEmailIsNull() {
            // Act & Assert
            assertThatThrownBy(() -> User.create(userId, null, password))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Email cannot be null");
        }

        @Test
        @DisplayName("Should throw exception when password is null")
        void shouldThrowExceptionWhenPasswordIsNull() {
            // Act & Assert
            assertThatThrownBy(() -> User.create(userId, email, null))
                .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("Authentication")
    class Authentication {

        @Test
        @DisplayName("Should successfully authenticate active user with correct password")
        void shouldSuccessfullyAuthenticateActiveUserWithCorrectPassword() {
            // Arrange
            User user = User.create(userId, email, password);
            user.activate();

            // Act
            AuthenticationResult result = user.authenticate(password);

            // Assert
            assertThat(result.isSuccess()).isTrue();
            assertThat(result.getUser()).isEqualTo(user);
            assertThat(user.getUncommittedEvents())
                .hasSize(1)
                .allSatisfy(event -> assertThat(event).isInstanceOf(UserAuthenticatedEvent.class));
        }

        @Test
        @DisplayName("Should fail authentication for inactive user")
        void shouldFailAuthenticationForInactiveUser() {
            // Arrange
            User user = User.create(userId, email, password);
            // User remains in PENDING_VERIFICATION status

            // Act
            AuthenticationResult result = user.authenticate(password);

            // Assert
            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getErrorMessage()).isEqualTo("Account inactive");
            assertThat(user.getUncommittedEvents())
                .hasSize(1)
                .allSatisfy(event -> {
                    assertThat(event).isInstanceOf(AuthenticationFailedEvent.class);
                    AuthenticationFailedEvent failedEvent = (AuthenticationFailedEvent) event;
                    assertThat(failedEvent.getReason()).isEqualTo("Account inactive");
                });
        }

        @Test
        @DisplayName("Should fail authentication for suspended user")
        void shouldFailAuthenticationForSuspendedUser() {
            // Arrange
            User user = User.create(userId, email, password);
            user.activate();
            user.suspend("Policy violation");

            // Act
            AuthenticationResult result = user.authenticate(password);

            // Assert
            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getErrorMessage()).isEqualTo("Account inactive");
        }

        @Test
        @DisplayName("Should fail authentication with wrong password")
        void shouldFailAuthenticationWithWrongPassword() {
            // Arrange
            User user = User.create(userId, email, password);
            user.activate();
            PlainPassword wrongPassword = new PlainPassword("WrongPass123!");

            // Act
            AuthenticationResult result = user.authenticate(wrongPassword);

            // Assert
            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getErrorMessage()).isEqualTo("Invalid credentials");
            assertThat(user.getUncommittedEvents())
                .hasSize(1)
                .allSatisfy(event -> {
                    assertThat(event).isInstanceOf(AuthenticationFailedEvent.class);
                    AuthenticationFailedEvent failedEvent = (AuthenticationFailedEvent) event;
                    assertThat(failedEvent.getReason()).isEqualTo("Invalid password");
                });
        }
    }

    @Nested
    @DisplayName("User State Management")
    class UserStateManagement {

        @Test
        @DisplayName("Should activate user")
        void shouldActivateUser() {
            // Arrange
            User user = User.create(userId, email, password);
            assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING_VERIFICATION);

            // Act
            user.activate();

            // Assert
            assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
            assertThat(user.getUpdatedAt()).isAfter(user.getCreatedAt());
        }

        @Test
        @DisplayName("Should suspend user")
        void shouldSuspendUser() {
            // Arrange
            User user = User.create(userId, email, password);
            user.activate();

            // Act
            user.suspend("Policy violation");

            // Assert
            assertThat(user.getStatus()).isEqualTo(UserStatus.SUSPENDED);
            assertThat(user.getUpdatedAt()).isAfter(user.getCreatedAt());
        }

        @Test
        @DisplayName("Should update password")
        void shouldUpdatePassword() {
            // Arrange
            User user = User.create(userId, email, password);
            PlainPassword newPassword = new PlainPassword("NewSecurePass456!");

            // Act
            user.updatePassword(newPassword);

            // Assert
            assertThat(user.getPassword().matches(newPassword)).isTrue();
            assertThat(user.getPassword().matches(password)).isFalse();
            assertThat(user.getUpdatedAt()).isAfter(user.getCreatedAt());
        }

        @Test
        @DisplayName("Should update profile")
        void shouldUpdateProfile() {
            // Arrange
            User user = User.create(userId, email, password);
            UserProfile newProfile = new UserProfile("John", "Doe", "UTC", "en-US");

            // Act
            user.updateProfile(newProfile);

            // Assert
            assertThat(user.getProfile()).isEqualTo(newProfile);
            assertThat(user.getUpdatedAt()).isAfter(user.getCreatedAt());
        }

        @Test
        @DisplayName("Should throw exception when updating profile with null")
        void shouldThrowExceptionWhenUpdatingProfileWithNull() {
            // Arrange
            User user = User.create(userId, email, password);

            // Act & Assert
            assertThatThrownBy(() -> user.updateProfile(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Profile cannot be null");
        }
    }

    @Nested
    @DisplayName("Domain Events")
    class DomainEvents {

        @Test
        @DisplayName("Should track uncommitted events")
        void shouldTrackUncommittedEvents() {
            // Arrange
            User user = User.create(userId, email, password);
            user.activate();

            // Act
            user.authenticate(password);

            // Assert
            assertThat(user.getUncommittedEvents()).hasSize(1);
            assertThat(user.getUncommittedEvents().get(0))
                .isInstanceOf(UserAuthenticatedEvent.class);
        }

        @Test
        @DisplayName("Should clear events when marked as committed")
        void shouldClearEventsWhenMarkedAsCommitted() {
            // Arrange
            User user = User.create(userId, email, password);
            user.activate();
            user.authenticate(password);
            assertThat(user.getUncommittedEvents()).hasSize(1);

            // Act
            user.markEventsAsCommitted();

            // Assert
            assertThat(user.getUncommittedEvents()).isEmpty();
        }

        @Test
        @DisplayName("Should return unmodifiable list of events")
        void shouldReturnUnmodifiableListOfEvents() {
            // Arrange
            User user = User.create(userId, email, password);
            user.activate();
            user.authenticate(password);

            // Act & Assert
            assertThatThrownBy(() -> user.getUncommittedEvents().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}