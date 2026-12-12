package com.cuotababb.exceptions;

public class SlugAlreadyUsedException extends RuntimeException {

	public SlugAlreadyUsedException(String slug) {
        super("El slug ya está en uso: " + slug);
    }
}
