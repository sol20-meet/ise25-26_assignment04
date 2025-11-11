package de.seuhd.campuscoffee.domain.exceptions;

/**
 * Exception thrown when an external service (e.g., OpenStreetMap API) fails or returns an error.
 * Used to wrap network errors, parse failures, and other downstream service issues.
 */
public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String message) {
        super(message);
    }
    
    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}

