package com.cuotababb.controller;

import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ResponseEntity.BodyBuilder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cuotababb.dto.auth.AuthResult;
import com.cuotababb.dto.auth.LoginRequest;
import com.cuotababb.dto.auth.MeResponse;
import com.cuotababb.dto.auth.AuthResponse;
import com.cuotababb.dto.auth.RegisterRequest;
import com.cuotababb.security.JwtService;
import com.cuotababb.service.AuthService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final long refreshTokenDays;
    private final boolean cookieSecure;
    
    public AuthController(AuthService authService, @Value("${JWT_REFRESH_TOKEN_DAYS:30}") long refreshTokenDays, @Value("${app.cookie.secure:false}") boolean cookieSecure) {
        this.authService = authService;
        this.refreshTokenDays = refreshTokenDays;
        this.cookieSecure=cookieSecure;
    }
    
    private void addRefreshCookie(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from("refresh_token", refreshToken)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(refreshTokenDays))
                .sameSite("Lax")
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
    
    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("refresh_token", "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/api/v1/auth")
                .maxAge(0)
                .sameSite("Lax")
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {

        AuthResult result = authService.register(request);

        

        addRefreshCookie(response, result.refreshToken());

        return ResponseEntity.status(HttpStatus.CREATED).body(result.response());
    }
    
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {

        AuthResult result = authService.login(request);

        addRefreshCookie(response, result.refreshToken());


        return ResponseEntity.status(HttpStatus.OK).body(result.response());
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@CookieValue(name = "refresh_token", required = false) String refreshToken, HttpServletResponse response) {
    	
        AuthResult result = authService.refresh(refreshToken);
        
        addRefreshCookie(response, result.refreshToken());


        return ResponseEntity.status(HttpStatus.OK).body(result.response());

    }
    
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = "refresh_token", required = false) String refreshToken, HttpServletResponse response) {
    	
    	authService.logout(refreshToken);

    	clearRefreshCookie(response);
    	
        return ResponseEntity.noContent().build();

    }
    
    @GetMapping("/me")
    public ResponseEntity<MeResponse> me(@AuthenticationPrincipal JwtService.AccessTokenClaims claims) {
    	return ResponseEntity.ok(authService.me(UUID.fromString(claims.userId())));
	}
    
}