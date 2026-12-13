package com.cuotababb.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.cuotababb.entity.RefreshToken;
import com.cuotababb.entity.User;
import com.cuotababb.entity.UserStatus;
import com.cuotababb.exceptions.RefreshTokenException;
import com.cuotababb.repository.RefreshTokenRepository;

import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();
    private final RefreshTokenRepository refreshTokens;
    private final Duration refreshTokenTtl;
    
    public RefreshTokenService(RefreshTokenRepository refreshTokens,@Value("${JWT_REFRESH_TOKEN_DAYS:30}") long refreshTokenDays) {
    	this.refreshTokens=refreshTokens;
    	this.refreshTokenTtl = Duration.ofDays(refreshTokenDays);
    }
    

    private String generateRefreshToken() {
        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        return BASE64_URL.encodeToString(tokenBytes);
    }
    
    public String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    @Transactional
    public String issue (User user) {
    	String token=generateRefreshToken();
    	String refreshTokenHash=hashToken(token);
    	Instant expiresAt = Instant.now().plus(refreshTokenTtl);
    	RefreshToken newToken= new RefreshToken(user,refreshTokenHash,expiresAt);
    	refreshTokens.save(newToken);
    	return token;
	}
    
    @Transactional(readOnly = true)
    public Optional<RefreshToken> validate(String rawRefreshToken) {
    	
    	String refreshTokenHash=hashToken(rawRefreshToken);
    	
    	Optional<RefreshToken> storedRefreshToken=refreshTokens.findByTokenHash(refreshTokenHash);

    	if (storedRefreshToken.isEmpty()) {
			return Optional.empty();
		}
    	else if (storedRefreshToken.get().getRevokedAt()!=null) {
			return Optional.empty();
		}
    	else if (!storedRefreshToken.get().getExpiresAt().isAfter(Instant.now())) {
			return Optional.empty();
		}
    	else if (storedRefreshToken.get().getUser().getStatus()!=UserStatus.ACTIVE) {
			return Optional.empty();
		}
    	else {
    		return storedRefreshToken;
    	}
    }
    
    @Transactional
    public void revokeToken(String rawRefreshToken) {
    	String refreshTokenHash=hashToken(rawRefreshToken);
    	
    	Optional<RefreshToken> storedToken=refreshTokens.findByTokenHash(refreshTokenHash);
    	
    	if(storedToken.isPresent()) {
    		if (storedToken.get().getRevokedAt()==null) {
    			storedToken.get().setRevokedAt(Instant.now());
			}
    	}

    }

    
    @Transactional
    public  RotatedRefreshToken rotateToken(String rawRefreshToken) {
        Optional<RefreshToken> oldToken = validate(rawRefreshToken);
        
        if (oldToken.isEmpty()){
        	throw new RefreshTokenException();
        }
        
        Instant now = Instant.now();
        oldToken.get().setRevokedAt(now);
        oldToken.get().setLastUsedAt(now);
        refreshTokens.save(oldToken.get());

        User user = oldToken.get().getUser();
        String newRefreshToken = issue(user);
        
        RefreshToken newToken = refreshTokens.findByTokenHash(hashToken(newRefreshToken)).get();
        oldToken.get().setReplacedByToken(newToken);
        
        return new RotatedRefreshToken(user, newRefreshToken);
    }

}
