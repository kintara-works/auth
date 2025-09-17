package com.kintara.auth.domain.valueobjects;

import de.mkammerer.argon2.Argon2Factory;
import de.mkammerer.argon2.Argon2Factory.Argon2Types;

import java.util.Objects;

public record HashedPassword(String hash, String salt) {

    private static final de.mkammerer.argon2.Argon2 ARGON2 = Argon2Factory.create(Argon2Types.ARGON2id);

    public HashedPassword {
        Objects.requireNonNull(hash, "Hash cannot be null");
        Objects.requireNonNull(salt, "Salt cannot be null");
        if (hash.trim().isEmpty()) {
            throw new IllegalArgumentException("Hash cannot be empty");
        }
        if (salt.trim().isEmpty()) {
            throw new IllegalArgumentException("Salt cannot be empty");
        }
    }

    public static HashedPassword fromPlain(PlainPassword plainPassword) {
        try {
            String hash = ARGON2.hash(2, 65536, 1, plainPassword.value().toCharArray());
            // Extract salt from hash for separate storage (Cassandra optimization)
            String salt = hash.substring(0, hash.lastIndexOf('$'));
            return new HashedPassword(hash, salt);
        } finally {
            ARGON2.wipeArray(plainPassword.value().toCharArray());
        }
    }

    public boolean matches(PlainPassword plainPassword) {
        try {
            return ARGON2.verify(hash, plainPassword.value().toCharArray());
        } finally {
            ARGON2.wipeArray(plainPassword.value().toCharArray());
        }
    }

    @Override
    public String toString() {
        return "[PROTECTED]";
    }
}