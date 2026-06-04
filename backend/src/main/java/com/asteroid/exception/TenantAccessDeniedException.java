package com.asteroid.exception;

/**
 * Thrown when a user attempts to access a resource belonging to another organization.
 * Mapped to HTTP 403 by GlobalExceptionHandler.
 */
public class TenantAccessDeniedException extends RuntimeException {
    public TenantAccessDeniedException(String message) {
        super(message);
    }
}
