package de.seuhd.campuscoffee.domain.impl.osmimport;

import de.seuhd.campuscoffee.domain.exceptions.NonCafeAmenityException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeMissingFieldsException;
import de.seuhd.campuscoffee.domain.model.CampusType;
import de.seuhd.campuscoffee.domain.model.OsmNode;
import de.seuhd.campuscoffee.domain.model.Pos;
import de.seuhd.campuscoffee.domain.model.PosType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Mapper that converts OSM node data to a POS domain model.
 * Maps OSM tags to POS entity fields according to business rules.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OsmMapper {

    /**
     * Maps an OSM node to a POS domain model.
     *
     * @param osmNode the OSM node to map
     * @return a POS domain model
     * @throws NonCafeAmenityException if amenity exists and is not "cafe"
     * @throws OsmNodeMissingFieldsException if required fields are missing
     */
    @NonNull
    public Pos mapToPos(@NonNull OsmNode osmNode) throws NonCafeAmenityException, OsmNodeMissingFieldsException {
        log.debug("Mapping OSM node {} to POS", osmNode.nodeId());
        
        Map<String, String> tags = osmNode.tags();
        
        // Validate amenity
        String amenity = tags.get("amenity");
        if (amenity != null && !"cafe".equals(amenity)) {
            throw new NonCafeAmenityException(amenity);
        }
        
        // Extract name (required)
        String name = tags.get("name");
        if (name == null || name.trim().isEmpty()) {
            throw new OsmNodeMissingFieldsException(osmNode.nodeId());
        }
        
        // Extract description (use name as fallback if description is missing)
        String description = tags.getOrDefault("description", "");
        if (description.isEmpty()) {
            description = tags.getOrDefault("name", "");
        }
        
        // Type is always CAFE (validated above)
        PosType type = PosType.CAFE;
        
        // Campus - default to ALTSTADT if not determinable from tags
        // Could be enhanced to determine from coordinates or address
        CampusType campus = CampusType.ALTSTADT;
        
        // Extract address fields
        String street = tags.get("addr:street");
        String houseNumber = tags.get("addr:housenumber");
        String postalCodeStr = tags.get("addr:postcode");
        String city = tags.get("addr:city");
        
        // Validate required address fields
        if (street == null || street.trim().isEmpty() ||
            houseNumber == null || houseNumber.trim().isEmpty() ||
            postalCodeStr == null || postalCodeStr.trim().isEmpty() ||
            city == null || city.trim().isEmpty()) {
            throw new OsmNodeMissingFieldsException(osmNode.nodeId());
        }
        
        // Parse postal code
        Integer postalCode;
        try {
            postalCode = Integer.parseInt(postalCodeStr.trim());
        } catch (NumberFormatException e) {
            log.warn("Invalid postal code '{}' for node {}, using 0", postalCodeStr, osmNode.nodeId());
            throw new OsmNodeMissingFieldsException(osmNode.nodeId());
        }
        
        return Pos.builder()
                .name(name.trim())
                .description(description.trim())
                .type(type)
                .campus(campus)
                .street(street.trim())
                .houseNumber(houseNumber.trim())
                .postalCode(postalCode)
                .city(city.trim())
                .build();
    }
}

