package com.cuotababb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.cuotababb.dto.auth.AuthResult;
import com.cuotababb.dto.auth.RegisterRequest;
import com.cuotababb.entity.RefreshToken;
import com.cuotababb.entity.Tenant;
import com.cuotababb.entity.User;
import com.cuotababb.entity.UserRole;
import com.cuotababb.repository.TenantRepository;
import com.cuotababb.repository.UserRepository;
import com.cuotababb.security.JwtService;
import com.cuotababb.security.JwtService.AccessTokenClaims;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class AuthServiceTest {

    @Autowired
    private AuthService service;

    @Autowired
    private UserRepository users;

    @Autowired
    private TenantRepository tenants;

    @Autowired
    private PasswordEncoder passEncoder;

    @Autowired
    private JwtService jwt;

    @Autowired
    private RefreshTokenService refreshTokens;

    @Test
    void authServiceRegistersUser() {
        RegisterRequest request = new RegisterRequest("Adam", "adam@gmail.com", "helloAdam", "acme");

        AuthResult result = service.register(request);

        assertNotNull(result);
        assertNotNull(result.response());
        assertNotNull(result.response().accessToken());
        assertFalse(result.response().accessToken().isBlank());
        assertEquals("Bearer", result.response().tokenType());
        assertEquals(jwt.accessTokenTtlSeconds(), result.response().expiresInSeconds());
        assertNotNull(result.refreshToken());
        assertFalse(result.refreshToken().isBlank());

        Tenant tenant = tenants.findBySlug("acme").orElseThrow();
        User user = users.findByEmail("adam@gmail.com").orElseThrow();

        assertEquals("acme", tenant.getName());
        assertEquals(UserRole.OWNER, user.getRole());
        assertEquals(tenant.getId(), user.getTenant().getId());
        assertNotEquals("helloAdam", user.getPasswordHash());
        assertTrue(passEncoder.matches("helloAdam", user.getPasswordHash()));

        AccessTokenClaims claims = jwt.parseAccessToken(result.response().accessToken());
        assertEquals(user.getId().toString(), claims.userId());
        assertEquals(tenant.getId().toString(), claims.tenantId());
        assertEquals(UserRole.OWNER.name(), claims.role());
        assertTrue(claims.expiresAt().isAfter(Instant.now()));

        Optional<RefreshToken> storedRefresh = refreshTokens.validate(result.refreshToken());
        assertTrue(storedRefresh.isPresent());
        assertEquals(user.getId(), storedRefresh.orElseThrow().getUser().getId());
    }
}