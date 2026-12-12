package com.cuotababb.exceptions;

public class InvalidCredentialsException extends RuntimeException {

	public InvalidCredentialsException() {
		super("Email o contraseña incorrectos");
	}
}
