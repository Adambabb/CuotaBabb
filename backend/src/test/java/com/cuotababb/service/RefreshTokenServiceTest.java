package com.cuotababb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import com.cuotababb.entity.RefreshToken;
import com.cuotababb.entity.Tenant;
import com.cuotababb.entity.User;
import com.cuotababb.entity.UserRole;
import com.cuotababb.entity.UserStatus;
import com.cuotababb.repository.RefreshTokenRepository;

@ExtendWith(MockitoExtension.class)
public class RefreshTokenServiceTest {
	
	@Mock
    private  RefreshTokenRepository refreshTokens;
	
	private  RefreshTokenService service;
	
	@BeforeEach
	public void setup() {
		service=new RefreshTokenService(refreshTokens,30);
	}
	
	@Test
	public void validateReturnsTokenWhenItIsValid() {
		
		String rawToken = "raw-refresh-token";
		
		String hash=service.hashToken(rawToken);
		
		Tenant tenant = new Tenant("Acme", "acme", false);
        User user = new User(tenant, "Adam", "adam@example.com", "hash", UserRole.OWNER);
        
        RefreshToken stored = new RefreshToken(user, hash, Instant.now().plusSeconds(3600));
        
        when(refreshTokens.findByTokenHash(hash)).thenReturn(Optional.of(stored));
        
        Optional<RefreshToken> result = service.validate(rawToken);

        assertTrue(result.isPresent());
        assertEquals(stored, result.orElseThrow());

        verify(refreshTokens).findByTokenHash(hash);
	}
	
	@Test
	public void validateReturnsEmptyWhenUserIsInactive() {
		
		String rawToken = "raw-refresh-token";
		
		String hash=service.hashToken(rawToken);
		
		Tenant tenant = new Tenant("Acme", "acme", false);
        User user = new User(tenant, "Adam", "adam@example.com", "hash", UserRole.OWNER);
        user.setStatus(UserStatus.INACTIVE);
        
        RefreshToken stored = new RefreshToken(user, hash, Instant.now().plusSeconds(3600));
        
        when(refreshTokens.findByTokenHash(hash)).thenReturn(Optional.of(stored));
        
        Optional<RefreshToken> result = service.validate(rawToken);

        assertTrue(result.isEmpty());

        verify(refreshTokens).findByTokenHash(hash);
	}
	
	@Test
	public void validateReturnsEmptyWhenStoredTokenIsNotFound() {
		
		String rawToken = "raw-refresh-token";
		String hash = service.hashToken(rawToken);

		when(refreshTokens.findByTokenHash(hash)).thenReturn(Optional.empty());

		Optional<RefreshToken> result = service.validate(rawToken);

		assertTrue(result.isEmpty());
		verify(refreshTokens).findByTokenHash(hash);
	}
	
	@Test
	public void validateReturnsEmptyWhenStoredTokenIsRevoked() {
		
		String rawToken = "raw-refresh-token";
		
		String hash=service.hashToken(rawToken);
		
		Tenant tenant = new Tenant("Acme", "acme", false);
        User user = new User(tenant, "Adam", "adam@example.com", "hash", UserRole.OWNER);
                
        RefreshToken stored = new RefreshToken(user, hash, Instant.now().plusSeconds(3600));
        
        stored.setRevokedAt(Instant.now());
        
        when(refreshTokens.findByTokenHash(hash)).thenReturn(Optional.of(stored));
        
        Optional<RefreshToken> result = service.validate(rawToken);

        assertTrue(result.isEmpty());

        verify(refreshTokens).findByTokenHash(hash);
	}

	@Test
	public void validateReturnsEmptyWhenStoredTokenIsExpired() {
		
		String rawToken = "raw-refresh-token";
		
		String hash=service.hashToken(rawToken);
		
		Tenant tenant = new Tenant("Acme", "acme", false);
        User user = new User(tenant, "Adam", "adam@example.com", "hash", UserRole.OWNER);
                
        RefreshToken stored = new RefreshToken(user, hash, Instant.now().plusSeconds(3600));
        
        stored.setExpiresAt(Instant.now().minusSeconds(60));
        
        when(refreshTokens.findByTokenHash(hash)).thenReturn(Optional.of(stored));
        
        Optional<RefreshToken> result = service.validate(rawToken);

        assertTrue(result.isEmpty());

        verify(refreshTokens).findByTokenHash(hash);
	}
	
	@Test
	public void issueSavesHashAndReturnsRawToken() {
		Tenant tenant = new Tenant("Acme", "acme", false);
        User user = new User(tenant, "Adam", "adam@example.com", "hash", UserRole.OWNER);
	    String rawToken = service.issue(user);

	    ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);

	    verify(refreshTokens).save(captor.capture());

	    RefreshToken saved = captor.getValue();

	    assertNotNull(rawToken);
	    assertEquals(service.hashToken(rawToken), saved.getTokenHash());
	    assertTrue(saved.getExpiresAt().isAfter(Instant.now()));
	}
	
	@Test
	public void hashTokenReturnsSameHashForSameToken() {
		assertEquals(service.hashToken("token"), service.hashToken("token"));
		assertNotEquals(service.hashToken("token"), service.hashToken("otro-token"));
	}
	

}
