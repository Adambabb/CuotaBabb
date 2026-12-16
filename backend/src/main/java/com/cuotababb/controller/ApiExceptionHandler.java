package com.cuotababb.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.cuotababb.exceptions.EmailAlreadyUsedException;
import com.cuotababb.exceptions.InvalidCredentialsException;
import com.cuotababb.exceptions.RefreshTokenException;
import com.cuotababb.exceptions.SlugAlreadyUsedException;
import com.cuotababb.exceptions.SlugEmptyException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCredentials(InvalidCredentialsException exception) {

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", exception.getMessage()));
    }
    
    @ExceptionHandler(RefreshTokenException.class)
    public ResponseEntity<Map<String, String>> handleRefreshTokenException(RefreshTokenException exception){
    	
    	return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message",exception.getMessage()));
    }
    
    @ExceptionHandler(EmailAlreadyUsedException.class)
    public ResponseEntity<Map<String, String>> handleEmailAlreadyUsedException(EmailAlreadyUsedException exception){
    	
    	return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message",exception.getMessage()));
    }
    
    @ExceptionHandler(SlugAlreadyUsedException.class)
    public ResponseEntity<Map<String, String>> handleSlugAlreadyUsedException(SlugAlreadyUsedException exception){
    	
    	return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message",exception.getMessage()));
    }
    
    @ExceptionHandler(SlugEmptyException.class)
    public ResponseEntity<Map<String, String>> handleSlugEmptyException(SlugEmptyException exception){
    	
    	return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message",exception.getMessage()));
    }
    
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String,String>> handleHttpMessageNotReadableException(HttpMessageNotReadableException exception){
    	
    	return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message","Malformed JSON request"));
    }
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String,String>> handleValidationException(MethodArgumentNotValidException exception){
    	
    	return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message","Validation failed"));
    }
}