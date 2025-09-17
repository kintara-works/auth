package com.kintara.auth.adapter.out.persistence;

import com.kintara.auth.application.port.UserRepositoryPort;
import com.kintara.auth.domain.model.User;
import com.kintara.auth.domain.model.UserProfile;
import com.kintara.auth.domain.model.UserStatus;
import com.kintara.auth.domain.valueobjects.Email;
import com.kintara.auth.domain.valueobjects.HashedPassword;
import com.kintara.auth.domain.valueobjects.UserId;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.Row;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.UUID;

@ApplicationScoped
public class CassandraUserRepository implements UserRepositoryPort {

    @Inject
    CqlSession session;

    private PreparedStatement findByEmailStmt;
    private PreparedStatement findByIdStmt;
    private PreparedStatement saveByEmailStmt;
    private PreparedStatement saveByIdStmt;
    private PreparedStatement existsByEmailStmt;

    void init() {
        findByEmailStmt = session.prepare(
            "SELECT * FROM auth.users_by_email WHERE email = ?"
        );
        findByIdStmt = session.prepare(
            "SELECT * FROM auth.users_by_id WHERE user_id = ?"
        );
        saveByEmailStmt = session.prepare(
            "INSERT INTO auth.users_by_email (email, user_id, password_hash, password_salt, status, profile_data, created_at, updated_at, version) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        saveByIdStmt = session.prepare(
            "INSERT INTO auth.users_by_id (user_id, email, profile_data, status, created_at, updated_at, version) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)"
        );
        existsByEmailStmt = session.prepare(
            "SELECT COUNT(*) FROM auth.users_by_email WHERE email = ?"
        );
    }

    @Override
    public Uni<User> findByEmail(Email email) {
        return Uni.createFrom().completionStage(
            session.executeAsync(findByEmailStmt.bind(email.value()))
        ).onItem().transform(resultSet -> {
            Row row = resultSet.one();
            if (row == null) {
                return null;
            }
            return mapRowToUser(row);
        });
    }

    @Override
    public Uni<User> findById(UserId userId) {
        return Uni.createFrom().completionStage(
            session.executeAsync(findByIdStmt.bind(userId.value()))
        ).onItem().transform(resultSet -> {
            Row row = resultSet.one();
            if (row == null) {
                return null;
            }
            return mapRowToUserFromId(row);
        });
    }

    @Override
    public Uni<User> save(User user) {
        String profileJson = String.format(
            "{\"firstName\":\"%s\",\"lastName\":\"%s\",\"timezone\":\"%s\",\"locale\":\"%s\"}",
            user.getProfile().firstName(),
            user.getProfile().lastName(),
            user.getProfile().timezone(),
            user.getProfile().locale()
        );

        return Uni.combine().all().unis(
            Uni.createFrom().completionStage(session.executeAsync(saveByEmailStmt.bind(
                user.getEmail().value(),
                user.getUserId().value(),
                user.getPassword().hash(),
                user.getPassword().salt(),
                user.getStatus().name(),
                profileJson,
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getVersion()
            ))),
            Uni.createFrom().completionStage(session.executeAsync(saveByIdStmt.bind(
                user.getUserId().value(),
                user.getEmail().value(),
                profileJson,
                user.getStatus().name(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getVersion()
            )))
        ).asTuple().onItem().transform(tuple -> user);
    }

    @Override
    public Uni<Boolean> existsByEmail(Email email) {
        return Uni.createFrom().completionStage(
            session.executeAsync(existsByEmailStmt.bind(email.value()))
        ).onItem().transform(resultSet -> {
            Row row = resultSet.one();
            return row != null && row.getLong(0) > 0;
        });
    }

    private User mapRowToUser(Row row) {
        UserId userId = new UserId(row.getUuid("user_id"));
        Email email = new Email(row.getString("email"));
        HashedPassword password = new HashedPassword(
            row.getString("password_hash"),
            row.getString("password_salt")
        );
        UserStatus status = UserStatus.valueOf(row.getString("status"));

        // Parse profile JSON (simplified)
        String profileData = row.getString("profile_data");
        UserProfile profile = parseProfile(profileData);

        User user = User.create(userId, email, null); // Can't reconstruct plain password
        user.setVersion(row.getLong("version"));
        return user;
    }

    private User mapRowToUserFromId(Row row) {
        // Similar mapping but from users_by_id table
        // This would need password lookup from users_by_email table
        UserId userId = new UserId(row.getUuid("user_id"));
        Email email = new Email(row.getString("email"));

        // For this implementation, we'd need to do a secondary lookup
        // In practice, you might denormalize or use a different approach
        return null; // Simplified for this example
    }

    private UserProfile parseProfile(String profileJson) {
        // Simple JSON parsing (in production, use proper JSON library)
        // For now, return default profile
        return UserProfile.defaultProfile();
    }
}