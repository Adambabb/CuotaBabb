package com.cuotababb.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import com.cuotababb.entity.UserRole;

import static org.junit.jupiter.api.Assertions.*;

public class JwtServiceTest {

    private final JwtService jwtService =
            new JwtService("test-secret-test-secret-test-secret-123456", 15);

    @Test
    void generatesAndParsesToken() {
        String token = jwtService.generateAccessToken("user-1", "tenant-1", UserRole.OWNER);

        JwtService.AccessTokenClaims claims = jwtService.parseAccessToken(token);

        assertEquals("user-1", claims.userId());
        assertEquals("tenant-1", claims.tenantId());
        assertEquals("OWNER", claims.role());
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateAccessToken("user-1", "tenant-1", UserRole.OWNER);

        assertThrows(JwtException.class, () -> jwtService.parseAccessToken(token + "x"));
    }

    @Test
    void rejectsExpiredToken() {
        JwtService expiredService =
                new JwtService("test-secret-test-secret-test-secret-123456", 0);
        String token = expiredService.generateAccessToken("user-1", "tenant-1", UserRole.OWNER);

        assertThrows(JwtException.class, () -> expiredService.parseAccessToken(token));
    }
}