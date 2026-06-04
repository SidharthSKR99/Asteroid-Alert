package com.asteroid.exception;

/**
 * Thrown when a requested resource (User, Organization, Role, etc.) is not found.
 * Mapped to HTTP 404 by GlobalExceptionHandler.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
