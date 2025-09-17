package com.kintara.auth.adapter.out.security;

import com.kintara.auth.application.port.TokenServicePort;
import com.kintara.auth.application.port.TokenValidationResult;
import com.kintara.auth.domain.model.User;
import com.kintara.auth.domain.valueobjects.UserId;
import io.smallrye.jwt.build.Jwt;
import io.smallrye.jwt.build.JwtClaimsBuilder;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@ApplicationScoped
public class JWTTokenService implements TokenServicePort {

    @ConfigProperty(name = "jwt.issuer", defaultValue = "auth")
    String issuer;

    @ConfigProperty(name = "jwt.access-token.duration", defaultValue = "PT15M")
    Duration accessTokenDuration;

    @ConfigProperty(name = "jwt.refresh-token.duration", defaultValue = "P30D")
    Duration refreshTokenDuration;

    @Override
    public String generateAccessToken(User user) {
        return Jwt.issuer(issuer)
            .subject(user.getUserId().toString())
            .audience("auth")
            .claim("email", user.getEmail().value())
            .claim("scope", "user")
            .claim("jti", UUID.randomUUID().toString())
            .expiresAt(Instant.now().plus(accessTokenDuration))
            .sign();
    }

    @Override
    public String generateRefreshToken(UserId userId) {
        return Jwt.issuer(issuer)
            .subject(userId.toString())
            .audience("auth")
            .claim("type", "refresh")
            .claim("jti", UUID.randomUUID().toString())
            .expiresAt(Instant.now().plus(refreshTokenDuration))
            .sign();
    }

    @Override
    public TokenValidationResult validateToken(String token) {
        try {
            // In a real implementation, you would parse and validate the JWT
            // For now, this is a placeholder that would use the JsonWebToken
            JsonWebToken jwt = parseToken(token);

            // Algorithm validation (prevent algorithm confusion)
            // Note: MicroProfile JWT spec requires RS256 by default
            // The algorithm validation is typically handled by the JWT parser

            // Check token blacklist (would be implemented with Redis/Cassandra)
            if (isTokenBlacklisted(jwt.getTokenID())) {
                return TokenValidationResult.invalid("Token revoked");
            }

            UserId userId = UserId.fromString(jwt.getSubject());
            return TokenValidationResult.valid(userId);
        } catch (Exception e) {
            return TokenValidationResult.invalid(e.getMessage());
        }
    }

    @Override
    public void revokeToken(String tokenId) {
        // Add token to blacklist (Redis/Cassandra implementation)
        // This would store the token ID until its expiration time
    }

    private JsonWebToken parseToken(String token) {
        // This would use proper JWT parsing logic
        // For now, it's a placeholder
        throw new UnsupportedOperationException("Token parsing not implemented");
    }

    private boolean isTokenBlacklisted(String tokenId) {
        // Check Redis or Cassandra blacklist
        return false;
    }
}