package com.kintara.auth.application.port;

import com.kintara.auth.domain.model.User;
import com.kintara.auth.domain.valueobjects.UserId;

public interface TokenServicePort {
    String generateAccessToken(User user);
    String generateRefreshToken(UserId userId);
    TokenValidationResult validateToken(String token);
    void revokeToken(String tokenId);
}

