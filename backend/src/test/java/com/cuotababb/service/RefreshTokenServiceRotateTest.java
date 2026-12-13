package com.cuotababb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.cuotababb.entity.RefreshToken;
import com.cuotababb.entity.Tenant;
import com.cuotababb.entity.User;
import com.cuotababb.entity.UserRole;
import com.cuotababb.repository.TenantRepository;
import com.cuotababb.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
public class RefreshTokenServiceRotateTest {
	
	@Autowired
    private RefreshTokenService refreshTokens;
	
	@Autowired
    private UserRepository users;

    @Autowired
    private TenantRepository tenants;
	
	
	@Transactional
	@Test
	public void rotateTokenComplete() {
		
		Tenant tenant = new Tenant("Acme", "acme", false);
		tenants.save(tenant);
        User user = new User(tenant, "Adam", "adam@example.com", "hash", UserRole.OWNER);
        users.save(user);
		String rawOldToken = refreshTokens.issue(user);
		
		Optional<RefreshToken> oldToken= refreshTokens.validate(rawOldToken);
		
		RotatedRefreshToken rotatedToken=refreshTokens.rotateToken(rawOldToken);
		
		String newRawToken = rotatedToken.newRefreshToken();
		
		Optional<RefreshToken> newToken=refreshTokens.validate(newRawToken);
		
		
		assertTrue(newToken.isPresent());
		assertTrue(oldToken.isPresent());
		assertTrue(oldToken.get().getRevokedAt()!=null);
		assertTrue(newToken.get().getRevokedAt()==null);
		assertTrue(refreshTokens.validate(rawOldToken).isEmpty());
		assertEquals(newToken.get().getId(), oldToken.get().getReplacedByToken().getId());
	}

}
