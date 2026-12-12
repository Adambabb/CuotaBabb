package com.cuotababb.dto.auth;

public record AuthResult(
		
		AuthResponse response,
		String refreshToken
) {
}