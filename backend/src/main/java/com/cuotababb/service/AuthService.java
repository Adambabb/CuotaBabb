package com.cuotababb.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cuotababb.dto.auth.AuthResponse;
import com.cuotababb.dto.auth.AuthResult;
import com.cuotababb.dto.auth.RegisterRequest;
import com.cuotababb.entity.Tenant;
import com.cuotababb.entity.User;
import com.cuotababb.entity.UserRole;
import com.cuotababb.exceptions.EmailAlreadyUsedException;
import com.cuotababb.exceptions.SlugAlreadyUsedException;
import com.cuotababb.exceptions.SlugEmptyException;
import com.cuotababb.repository.TenantRepository;
import com.cuotababb.repository.UserRepository;
import com.cuotababb.security.JwtService;

import java.text.Normalizer;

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

	
}
