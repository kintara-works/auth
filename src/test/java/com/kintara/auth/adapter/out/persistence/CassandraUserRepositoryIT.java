package com.kintara.auth.adapter.out.persistence;

import com.kintara.auth.domain.model.User;
import com.kintara.auth.domain.valueobjects.Email;
import com.kintara.auth.domain.valueobjects.PlainPassword;
import com.kintara.auth.domain.valueobjects.UserId;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import org.junit.jupiter.api.*;
import org.testcontainers.containers.CassandraContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@QuarkusTest
@TestProfile(CassandraTestProfile.class)
@Testcontainers
@DisplayName("Cassandra User Repository Integration Tests")
class CassandraUserRepositoryIT {

    @Container
    static final CassandraContainer<?> cassandraContainer = new CassandraContainer<>("cassandra:4.1")
            .withExposedPorts(9042)
            .withStartupTimeout(java.time.Duration.ofMinutes(3));

    @Inject
    CassandraUserRepository userRepository;

    private User testUser;
    private Email testEmail;
    private UserId testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UserId.fromString(UUID.randomUUID().toString());
        testEmail = new Email("test" + System.currentTimeMillis() + "@example.com");
        PlainPassword password = new PlainPassword("SecurePass123!");
        testUser = User.create(testUserId, testEmail, password);
        testUser.activate();
    }

    @Nested
    @DisplayName("User Storage Operations")
    class UserStorageOperations {

        @Test
        @DisplayName("Should save and retrieve user successfully")
        void shouldSaveAndRetrieveUserSuccessfully() {
            // Act
            Uni<User> saveResult = userRepository.save(testUser);
            saveResult.await().indefinitely();

            Uni<User> findResult = userRepository.findByEmail(testEmail);
            User retrievedUser = findResult.await().indefinitely();

            // Assert
            assertThat(retrievedUser).isNotNull();
            assertThat(retrievedUser.getUserId()).isEqualTo(testUserId);
            assertThat(retrievedUser.getEmail()).isEqualTo(testEmail);
            assertThat(retrievedUser.getStatus()).isEqualTo(testUser.getStatus());
            assertThat(retrievedUser.getProfile()).isNotNull();
            assertThat(retrievedUser.getCreatedAt()).isNotNull();
            assertThat(retrievedUser.getUpdatedAt()).isNotNull();
        }

        @Test
        @DisplayName("Should return null when user not found by email")
        void shouldReturnNullWhenUserNotFoundByEmail() {
            // Arrange
            Email nonExistentEmail = new Email("nonexistent@example.com");

            // Act
            Uni<User> findResult = userRepository.findByEmail(nonExistentEmail);
            User retrievedUser = findResult.await().indefinitely();

            // Assert
            assertThat(retrievedUser).isNull();
        }

        @Test
        @DisplayName("Should update existing user")
        void shouldUpdateExistingUser() {
            // Arrange
            userRepository.save(testUser).await().indefinitely();

            // Modify user
            testUser.suspend("Test suspension");

            // Act
            userRepository.save(testUser).await().indefinitely();
            User updatedUser = userRepository.findByEmail(testEmail).await().indefinitely();

            // Assert
            assertThat(updatedUser).isNotNull();
            assertThat(updatedUser.getStatus()).isEqualTo(com.kintara.auth.domain.model.UserStatus.SUSPENDED);
            assertThat(updatedUser.getUpdatedAt()).isAfter(updatedUser.getCreatedAt());
        }

        @Test
        @DisplayName("Should find user by userId")
        void shouldFindUserByUserId() {
            // Arrange
            userRepository.save(testUser).await().indefinitely();

            // Act
            Uni<User> findResult = userRepository.findById(testUserId);
            User retrievedUser = findResult.await().indefinitely();

            // Assert
            assertThat(retrievedUser).isNotNull();
            assertThat(retrievedUser.getUserId()).isEqualTo(testUserId);
            assertThat(retrievedUser.getEmail()).isEqualTo(testEmail);
        }

        @Test
        @DisplayName("Should return null when user not found by id")
        void shouldReturnNullWhenUserNotFoundById() {
            // Arrange
            UserId nonExistentId = UserId.generate();

            // Act
            Uni<User> findResult = userRepository.findById(nonExistentId);
            User retrievedUser = findResult.await().indefinitely();

            // Assert
            assertThat(retrievedUser).isNull();
        }
    }

    @Nested
    @DisplayName("User Profile Operations")
    class UserProfileOperations {

        @Test
        @DisplayName("Should persist and retrieve user profile")
        void shouldPersistAndRetrieveUserProfile() {
            // Arrange
            com.kintara.auth.domain.model.UserProfile profile =
                new com.kintara.auth.domain.model.UserProfile("John", "Doe", "UTC", "en-US");
            testUser.updateProfile(profile);

            // Act
            userRepository.save(testUser).await().indefinitely();
            User retrievedUser = userRepository.findByEmail(testEmail).await().indefinitely();

            // Assert
            assertThat(retrievedUser).isNotNull();
            assertThat(retrievedUser.getProfile()).isNotNull();
            assertThat(retrievedUser.getProfile().firstName()).isEqualTo("John");
            assertThat(retrievedUser.getProfile().lastName()).isEqualTo("Doe");
            assertThat(retrievedUser.getProfile().timezone()).isEqualTo("UTC");
            assertThat(retrievedUser.getProfile().locale()).isEqualTo("en-US");
        }
    }

    @Nested
    @DisplayName("Concurrent Operations")
    class ConcurrentOperations {

        @Test
        @DisplayName("Should handle concurrent user creation")
        void shouldHandleConcurrentUserCreation() {
            // Arrange
            UserId userId1 = UserId.generate();
            UserId userId2 = UserId.generate();
            Email email1 = new Email("concurrent1@example.com");
            Email email2 = new Email("concurrent2@example.com");

            User user1 = User.create(userId1, email1, new PlainPassword("Password1!"));
            User user2 = User.create(userId2, email2, new PlainPassword("Password2!"));

            // Act
            Uni<User> save1 = userRepository.save(user1);
            Uni<User> save2 = userRepository.save(user2);

            Uni.combine().all().unis(save1, save2).asTuple().await().indefinitely();

            // Assert
            User retrievedUser1 = userRepository.findByEmail(email1).await().indefinitely();
            User retrievedUser2 = userRepository.findByEmail(email2).await().indefinitely();

            assertThat(retrievedUser1).isNotNull();
            assertThat(retrievedUser2).isNotNull();
            assertThat(retrievedUser1.getUserId()).isEqualTo(userId1);
            assertThat(retrievedUser2.getUserId()).isEqualTo(userId2);
        }
    }

    @Nested
    @DisplayName("Data Integrity")
    class DataIntegrity {

        @Test
        @DisplayName("Should maintain data consistency across operations")
        void shouldMaintainDataConsistencyAcrossOperations() {
            // Arrange
            userRepository.save(testUser).await().indefinitely();

            // Act - Multiple operations
            testUser.activate();
            userRepository.save(testUser).await().indefinitely();

            PlainPassword newPassword = new PlainPassword("NewSecurePass456!");
            testUser.updatePassword(newPassword);
            userRepository.save(testUser).await().indefinitely();

            com.kintara.auth.domain.model.UserProfile newProfile =
                new com.kintara.auth.domain.model.UserProfile("Jane", "Smith", "EST", "en-US");
            testUser.updateProfile(newProfile);
            userRepository.save(testUser).await().indefinitely();

            // Assert
            User finalUser = userRepository.findByEmail(testEmail).await().indefinitely();
            assertThat(finalUser).isNotNull();
            assertThat(finalUser.getStatus()).isEqualTo(com.kintara.auth.domain.model.UserStatus.ACTIVE);
            assertThat(finalUser.getPassword().matches(newPassword)).isTrue();
            assertThat(finalUser.getProfile().firstName()).isEqualTo("Jane");
            assertThat(finalUser.getProfile().lastName()).isEqualTo("Smith");
        }

        @Test
        @DisplayName("Should handle null values appropriately")
        void shouldHandleNullValuesAppropriately() {
            // Act & Assert
            assertThatThrownBy(() -> userRepository.save(null).await().indefinitely())
                .isInstanceOf(RuntimeException.class);

            assertThatThrownBy(() -> userRepository.findByEmail(null).await().indefinitely())
                .isInstanceOf(RuntimeException.class);

            assertThatThrownBy(() -> userRepository.findById(null).await().indefinitely())
                .isInstanceOf(RuntimeException.class);
        }
    }
}