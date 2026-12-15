package org.bank.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

@Service
public class JwtService {

    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        String secret = properties.getSecret();

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret must be configured"
            );
        }

        try {
            byte[] key = Decoders.BASE64.decode(secret);
            this.signingKey = Keys.hmacShaKeyFor(key);
        } catch (RuntimeException exception) {
            throw new IllegalStateException(
                    "Invalid JWT signing key configuration",
                    exception
            );
        }
    }

    public Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public GatewayUserPrincipal extractPrincipal(String token) {

        Claims claims = extractAllClaims(token);

        String username = claims.getSubject();

        Object rawUserId = claims.get("userId");

        String role = claims.get("role", String.class);

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT subject is missing"
            );
        }

        if (claims.getExpiration() == null) {
            throw new IllegalArgumentException(
                    "JWT expiration is missing"
            );
        }

        if (rawUserId == null) {
            throw new IllegalArgumentException(
                    "JWT userId is missing"
            );
        }

        Long userId;

        if (rawUserId instanceof Number number) {
            userId = number.longValue();
        } else {
            userId = Long.parseLong(rawUserId.toString());
        }

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid JWT userId"
            );
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT role is missing"
            );
        }

        return new GatewayUserPrincipal(
                userId,
                username,
                role
        );
    }
}