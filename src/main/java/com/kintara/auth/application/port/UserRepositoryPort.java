package com.kintara.auth.application.port;

import com.kintara.auth.domain.model.User;
import com.kintara.auth.domain.valueobjects.Email;
import com.kintara.auth.domain.valueobjects.UserId;
import io.smallrye.mutiny.Uni;

public interface UserRepositoryPort {
    Uni<User> findByEmail(Email email);
    Uni<User> findById(UserId userId);
    Uni<User> save(User user);
    Uni<Boolean> existsByEmail(Email email);
}