package com.cuotababb.exceptions;

public class RefreshTokenException extends RuntimeException{
	
	public RefreshTokenException() {
        super("Ha habido un problema con el token");
    }
}
