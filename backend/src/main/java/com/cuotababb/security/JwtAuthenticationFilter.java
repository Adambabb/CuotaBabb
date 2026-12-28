package com.cuotababb.security;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.cuotababb.security.JwtService.AccessTokenClaims;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class JwtAuthenticationFilter extends OncePerRequestFilter{

	private final JwtService service;
	
	public JwtAuthenticationFilter(JwtService service ) {
		
		this.service=service;
	}
	
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		
		String authHeader= request.getHeader("Authorization");
		
		if (authHeader==null || authHeader.isEmpty() || !authHeader.startsWith("Bearer ")) {
			filterChain.doFilter(request, response);
			return;
		}
		
		AccessTokenClaims accesToken;

		try {
			String token=authHeader.substring(7);

			accesToken =service.parseAccessToken(token);
			
			TenantContext.save( UUID.fromString(accesToken.tenantId()));

		}
		catch (JwtException | IllegalArgumentException ex) {
			filterChain.doFilter(request, response);
			return;
		}
		
		try {
			
			Authentication auth = UsernamePasswordAuthenticationToken.authenticated(accesToken,null,List.of(new SimpleGrantedAuthority("ROLE_" + accesToken.role())));
			
			SecurityContextHolder.getContext().setAuthentication(auth);
			
			filterChain.doFilter(request, response);
		} 

		finally {
			
			SecurityContextHolder.clearContext();
			TenantContext.clean();
			
		}

		
	}
}
