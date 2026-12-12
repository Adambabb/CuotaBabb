package com.cuotababb.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.cuotababb.entity.UserRole;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final SecretKey key;
    private final Duration accessTokenTtl;

    public JwtService(
            @Value("${JWT_SECRET}") String secret,
            @Value("${JWT_ACCESS_TOKEN_MINUTES:15}") long ttlMinutes) {

        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.accessTokenTtl = Duration.ofMinutes(ttlMinutes);
    }

    public long accessTokenTtlSeconds() {
    	return accessTokenTtl.toSeconds();
    }
    
    public String generateAccessToken(String userId, String tenantId, UserRole role) {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userId)
                .claim("tenantId", tenantId)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(key)
                .compact();
    }

    public AccessTokenClaims parseAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new AccessTokenClaims(
                claims.getSubject(),
                claims.get("tenantId", String.class),
                claims.get("role", String.class),
                claims.getExpiration().toInstant()
        );
    }

    public record AccessTokenClaims(
            String userId,
            String tenantId,
            String role,
            Instant expiresAt) {
    }
    
}
