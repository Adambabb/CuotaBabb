package com.cuotababb.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import com.cuotababb.dto.auth.LoginRequest;
import com.cuotababb.dto.auth.RegisterRequest;
import com.cuotababb.entity.RefreshToken;
import com.cuotababb.entity.Tenant;
import com.cuotababb.entity.User;
import com.cuotababb.entity.UserRole;
import com.cuotababb.entity.UserStatus;
import com.cuotababb.exceptions.InvalidCredentialsException;
import com.cuotababb.exceptions.RefreshTokenException;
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
    public void authServiceRegistersUser() {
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
    
    @Test
    public void loginFailsWhenEmailDoesNotExist() {
    	
    	LoginRequest login=new LoginRequest("missing-user@example.com", "helloAdam");
    	    	
    	assertThrows(InvalidCredentialsException.class, ()->service.login(login));
    }
    
    @Test
    public void loginFailsWhenPasswordIsIncorrect() {
    	
    	Tenant tenant=new Tenant("acme", "acme-slug", false);
    	tenants.save(tenant);
		String hash=passEncoder.encode("helloAdam");
    	User user = new User(tenant,"Adam", "wrong-password@example.com",hash, UserRole.OWNER);
    	users.save(user);
    	
    	LoginRequest login=new LoginRequest("wrong-password@example.com", "fakePassword");
    	    	
    	assertThrows(InvalidCredentialsException.class, ()->service.login(login));
    }
    
    @Test
    public void loginFailsWhenUserIsInactive() {
    	
    	Tenant tenant=new Tenant("acme", "acme-slug", false);
    	tenants.save(tenant);
		String hash=passEncoder.encode("helloAdam");
    	User user = new User(tenant,"Adam", "adam@gmail.com",hash, UserRole.OWNER);
    	user.setStatus(UserStatus.INACTIVE);
    	users.save(user);
    	
    	LoginRequest login=new LoginRequest("adam@gmail.com", "helloAdam");
    	    	
    	assertThrows(InvalidCredentialsException.class, ()->service.login(login));
    }
    
    @Test
    public void loginCompleted() {
    	
    	Tenant tenant=new Tenant("acme", "acme-slug", false);
    	tenants.save(tenant);
		String hash=passEncoder.encode("helloAdam");
    	User user = new User(tenant,"Adam", "adam@gmail.com",hash, UserRole.OWNER);
    	users.save(user);
    	
    	Instant beforeLogin = Instant.now();
    
    	LoginRequest login=new LoginRequest("adam@gmail.com", "helloAdam");
    	
    	AuthResult result=service.login(login);
    	
    	User loggedUser = users.findByEmail("adam@gmail.com").orElseThrow();
    	
        AccessTokenClaims claims = jwt.parseAccessToken(result.response().accessToken());
    	
        assertEquals(user.getId().toString(), claims.userId());
        assertEquals(tenant.getId().toString(), claims.tenantId());
        assertEquals(UserRole.OWNER.name(), claims.role());
        assertTrue(claims.expiresAt().isAfter(Instant.now()));
        
        assertNotNull(loggedUser.getLastLoginAt());
        assertFalse(loggedUser.getLastLoginAt().isBefore(beforeLogin));
        
        assertNotNull(result.refreshToken());
        assertTrue(refreshTokens.validate(result.refreshToken()).isPresent());
    	
    }
    
    @Test
    public void refreshCorrect() {
    	
    	Tenant tenant=new Tenant("acme", "acme-slug", false);
    	tenants.save(tenant);
		String hash=passEncoder.encode("helloAdam");
    	User user = new User(tenant,"Adam", "adam@gmail.com",hash, UserRole.OWNER);
    	users.save(user);
    
    	LoginRequest login=new LoginRequest("adam@gmail.com", "helloAdam");
    	
    	AuthResult result=service.login(login);
        AccessTokenClaims claims = jwt.parseAccessToken(result.response().accessToken());
    	
    	AuthResult newResult=service.refresh(result.refreshToken());
        AccessTokenClaims newClaims = jwt.parseAccessToken(newResult.response().accessToken());
        
        assertEquals(claims.userId(), newClaims.userId());
        assertEquals(claims.tenantId(), newClaims.tenantId());
        assertEquals(claims.role(), newClaims.role());
        assertTrue(refreshTokens.validate(result.refreshToken()).isEmpty());
        assertTrue(refreshTokens.validate(newResult.refreshToken()).isPresent());

    }
    
    @Test
    public void refreshIncorrect() {
    	
    	assertThrows(RefreshTokenException.class,() ->service.refresh(""));

    }
    
    @Test
    public void refreshReused() {

    	Tenant tenant=new Tenant("acme", "acme-slug", false);
    	tenants.save(tenant);
		String hash=passEncoder.encode("helloAdam");
    	User user = new User(tenant,"Adam", "adam@gmail.com",hash, UserRole.OWNER);
    	users.save(user);
    
    	LoginRequest login=new LoginRequest("adam@gmail.com", "helloAdam");
    	
    	AuthResult result=service.login(login);
    	
    	service.refresh(result.refreshToken());
        
    	assertThrows(RefreshTokenException.class,() ->service.refresh(result.refreshToken()));

    }
    
    @Test
    public void refreshRevoked() {
    	Tenant tenant=new Tenant("acme", "acme-slug", false);
    	tenants.save(tenant);
		String hash=passEncoder.encode("helloAdam");
    	User user = new User(tenant,"Adam", "adam@gmail.com",hash, UserRole.OWNER);
    	users.save(user);
    	String raw = refreshTokens.issue(user);
    	
    	refreshTokens.revokeToken(raw);
        
    	assertThrows(RefreshTokenException.class,() ->service.refresh(raw));

    }
    
    @Test
    public void logout() {
    	Tenant tenant=new Tenant("acme", "acme-slug", false);
    	tenants.save(tenant);
		String hash=passEncoder.encode("helloAdam");
    	User user = new User(tenant,"Adam", "adam@gmail.com",hash, UserRole.OWNER);
    	users.save(user);
    	
    	String raw = refreshTokens.issue(user);
    	assertTrue(refreshTokens.validate(raw).isPresent());

    	service.logout(raw);
    	assertTrue(refreshTokens.validate(raw).isEmpty());
    	
    	assertDoesNotThrow(() -> service.logout(raw));
    	
    }
    
    @Test
    public void logoutNull() {

    	assertDoesNotThrow(() -> service.logout(null));
    	
    }
    
    @Test
    public void logoutEmpty() {

    	assertDoesNotThrow(() -> service.logout(""));
    	
    }
    
}