package de.seuhd.campuscoffee.domain.exceptions;

/**
 * Exception thrown when an OpenStreetMap node ID is invalid (e.g., negative or parse failure).
 */
public class InvalidNodeIdException extends RuntimeException {
    public InvalidNodeIdException(String message) {
        super("Invalid OSM node ID: " + message);
    }
    
    public InvalidNodeIdException(Long nodeId) {
        super("Invalid OSM node ID: " + nodeId + " (must be positive)");
    }
}

