package de.seuhd.campuscoffee.domain.exceptions;

/**
 * Exception thrown when an OpenStreetMap node has an amenity tag that is not "cafe".
 * This represents a validation error: only cafes can be imported as POS.
 */
public class NonCafeAmenityException extends RuntimeException {
    public NonCafeAmenityException(String amenity) {
        super("OSM node has amenity='" + amenity + "', but only amenity='cafe' is allowed.");
    }
}

