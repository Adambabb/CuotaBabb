package com.cuotababb.exceptions;

public class SlugEmptyException extends RuntimeException {

	public SlugEmptyException(String slug) {
        super("El slug está vacio: " + slug);
    }
}
