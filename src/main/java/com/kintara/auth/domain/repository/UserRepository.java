package com.kintara.auth.domain.repository;

import com.kintara.auth.domain.model.User;
import com.kintara.auth.domain.valueobjects.Email;
import com.kintara.auth.domain.valueobjects.UserId;

import java.util.Optional;
import java.util.concurrent.CompletionStage;

public interface UserRepository {
    CompletionStage<Optional<User>> findByEmail(Email email);
    CompletionStage<Optional<User>> findById(UserId userId);
    CompletionStage<User> save(User user);
    CompletionStage<Boolean> existsByEmail(Email email);
    CompletionStage<Void> delete(UserId userId);
}