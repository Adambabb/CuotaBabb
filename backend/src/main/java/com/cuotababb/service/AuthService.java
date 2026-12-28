package com.cuotababb.service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cuotababb.dto.auth.AuthResponse;
import com.cuotababb.dto.auth.AuthResult;
import com.cuotababb.dto.auth.LoginRequest;
import com.cuotababb.dto.auth.MeResponse;
import com.cuotababb.dto.auth.RegisterRequest;
import com.cuotababb.entity.Tenant;
import com.cuotababb.entity.User;
import com.cuotababb.entity.UserRole;
import com.cuotababb.entity.UserStatus;
import com.cuotababb.exceptions.EmailAlreadyUsedException;
import com.cuotababb.exceptions.InvalidCredentialsException;
import com.cuotababb.exceptions.RefreshTokenException;
import com.cuotababb.exceptions.SlugAlreadyUsedException;
import com.cuotababb.exceptions.SlugEmptyException;
import com.cuotababb.repository.TenantRepository;
import com.cuotababb.repository.UserRepository;
import com.cuotababb.security.JwtService;

import java.text.Normalizer;
import java.time.Instant;

@Service
public class AuthService {
	private final UserRepository users;
	private final TenantRepository tenants;
	private final PasswordEncoder passEncoder;
	private final JwtService jwt;
	private final RefreshTokenService refreshTokens;
	
	public AuthService(UserRepository users, TenantRepository tenants, PasswordEncoder passEncoder, JwtService jwt, RefreshTokenService refreshTokens) {
		super();
		this.users = users;
		this.tenants = tenants;
		this.passEncoder = passEncoder;
		this.jwt = jwt;
		this.refreshTokens=refreshTokens;
	}
	
	@Transactional
	public AuthResult register(RegisterRequest request) {
		
		String email=request.email().trim().toLowerCase(Locale.ROOT);
		
		if (users.existsByEmail(email)) {
			throw new EmailAlreadyUsedException(email);
		}
		
		String slug = Normalizer.normalize(request.tenantName(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");		
		
		if (slug.isBlank()) {
			throw new SlugEmptyException(slug);
		}
		else if(slug.length()>80) {
			slug = slug.substring(0, 80).replaceAll("-$", "");
		}
		
		if (tenants.existsBySlug(slug)) {
			throw new SlugAlreadyUsedException(slug);
		}
		
		Tenant tenant=new Tenant(request.tenantName(),slug,false);
		tenants.save(tenant);
		
		String hash=passEncoder.encode(request.password());
		
		User user= new User(tenant,request.name(),email,hash,UserRole.OWNER);
		users.save(user);
		
		String accessToken=jwt.generateAccessToken(user.getId().toString(), tenant.getId().toString(), user.getRole());	
		
		String refresh=refreshTokens.issue(user);
		
		AuthResponse response=new AuthResponse(accessToken,"Bearer",jwt.accessTokenTtlSeconds());
		
		AuthResult result= new AuthResult(response,refresh);
		
		return result;
		
	}
	
	@Transactional
	public AuthResult login(LoginRequest login) {
		String email=login.email().trim().toLowerCase(Locale.ROOT);
		
    	Optional<User> storedUser=users.findByEmail(email);
    	
    	if (storedUser.isEmpty()) {
    		throw new InvalidCredentialsException();
    	}else if (!passEncoder.matches(login.password(), storedUser.get().getPasswordHash())) {
    		throw new InvalidCredentialsException();
		} else if (storedUser.get().getStatus()!=UserStatus.ACTIVE) {
    		throw new InvalidCredentialsException();
		}
    	
    	storedUser.get().setLastLoginAt(Instant.now());
    	
    	String accessToken=jwt.generateAccessToken(storedUser.get().getId().toString(), storedUser.get().getTenant().getId().toString(), storedUser.get().getRole());
    	
		AuthResponse response=new AuthResponse(accessToken,"Bearer",jwt.accessTokenTtlSeconds());
    	
		String refresh=refreshTokens.issue(storedUser.get());
		
    	AuthResult result=new AuthResult(response,refresh);
    	
    	return result;

	}
	
	@Transactional
	public AuthResult refresh(String rawRefreshToken) {
		
		if (rawRefreshToken == null || rawRefreshToken.isEmpty()) {
			throw new RefreshTokenException();
		}
		
		RotatedRefreshToken rotatedRefreshToken= refreshTokens.rotateToken(rawRefreshToken);
		
		User user=rotatedRefreshToken.user();
		
		String accessToken=jwt.generateAccessToken(user.getId().toString(), user.getTenant().getId().toString(), user.getRole());
		
		AuthResponse response=new AuthResponse(accessToken,"Bearer",jwt.accessTokenTtlSeconds());
		
		AuthResult result= new AuthResult(response,rotatedRefreshToken.newRefreshToken());
		
		return result;
	}
	
	@Transactional
	public void logout(String rawRefreshToken) {
		
		if( rawRefreshToken != null && !rawRefreshToken.isBlank()) {
			refreshTokens.revokeToken(rawRefreshToken);
		}
		
	}
	
	@Transactional(readOnly = true)
	public MeResponse me(UUID userId) {
		
		Optional<User> user=users.findById(userId);
		
		if (user.isPresent()) {
			return MeResponse.from(user.get());
		}
		throw new InvalidCredentialsException();
	}

	
}
