package com.cuotababb.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.cuotababb.entity.UserRole;
import com.cuotababb.security.JwtService.AccessTokenClaims;

import jakarta.servlet.FilterChain;

public class JwtAuthenticationFilterTest {

	private final JwtService jwtService =new JwtService("test-secret-test-secret-test-secret-123456", 15);
	

	private UUID userId;
	private UUID tenantId;
	private String token;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;
	private AtomicReference<Authentication> authInside;
	private AtomicReference<UUID> tenantInside;
	private AtomicBoolean chainCalled;

	@BeforeEach
	void setUp() {
	    TenantContext.clean();
	    SecurityContextHolder.clearContext();
	    
	    chainCalled=new AtomicBoolean(false);
	    
	    userId = UUID.randomUUID();
	    tenantId = UUID.randomUUID();
	    token = jwtService.generateAccessToken(
	            userId.toString(), tenantId.toString(), UserRole.OWNER);

	    request = new MockHttpServletRequest();
	    response = new MockHttpServletResponse();

	    authInside = new AtomicReference<>();
	    tenantInside = new AtomicReference<>();
	}
	
	@AfterEach
	void clean() {
	    TenantContext.clean();
	    SecurityContextHolder.clearContext();
	}
	
	@Test
	void validTokenAuthentication() {

		request.addHeader("Authorization", "Bearer " + token);
		
		
		FilterChain chain = (req, res) -> {
		    authInside.set(SecurityContextHolder.getContext().getAuthentication());
		    tenantInside.set(TenantContext.obtain());
		    chainCalled.set(true);
		};
		
		
		assertDoesNotThrow(()-> new JwtAuthenticationFilter(jwtService).doFilter(request, response, chain));
		assertNotNull(authInside.get());
		assertTrue(authInside.get().isAuthenticated());
		AccessTokenClaims claims = (AccessTokenClaims) authInside.get().getPrincipal();
		assertEquals(userId.toString(), claims.userId());
		assertEquals("ROLE_OWNER",authInside.get().getAuthorities().iterator().next().getAuthority());
		assertEquals(tenantId, tenantInside.get());

		assertNull(SecurityContextHolder.getContext().getAuthentication());
		assertNull(TenantContext.obtain());
		assertTrue(chainCalled.get());
	}
	
	
	@Test
	void invalidTokenAuthentication() {

		request.addHeader("Authorization", "Bearer " + "fakeToken");
		
		
		FilterChain chain = (req, res) -> {
		    authInside.set(SecurityContextHolder.getContext().getAuthentication());
		    tenantInside.set(TenantContext.obtain());
		    chainCalled.set(true);
		};
		
		
		assertDoesNotThrow(()-> new JwtAuthenticationFilter(jwtService).doFilter(request, response, chain));

		
		assertNull(authInside.get());
		assertNull(tenantInside.get());
		assertNull(SecurityContextHolder.getContext().getAuthentication());
		assertNull(TenantContext.obtain());
		assertTrue(chainCalled.get());
	}
	
	@Test
	void invalidAuthorizationAuthentication() {
		
		
		FilterChain chain = (req, res) -> {
		    authInside.set(SecurityContextHolder.getContext().getAuthentication());
		    tenantInside.set(TenantContext.obtain());
		    chainCalled.set(true);
		};
		
		
		assertDoesNotThrow(()-> new JwtAuthenticationFilter(jwtService).doFilter(request, response, chain));

		
		assertNull(authInside.get());
		assertNull(tenantInside.get());
		assertNull(SecurityContextHolder.getContext().getAuthentication());
		assertNull(TenantContext.obtain());
		assertTrue(chainCalled.get());
	}
	
	
	
}
