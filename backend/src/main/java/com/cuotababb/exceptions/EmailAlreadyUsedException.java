package com.cuotababb.exceptions;

public class EmailAlreadyUsedException extends RuntimeException{
	
	public EmailAlreadyUsedException(String email) {
        super("El email ya está en uso: " + email);
    }
}
