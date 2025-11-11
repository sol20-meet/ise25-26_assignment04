package de.seuhd.campuscoffee.data.impl.osmimport;

import de.seuhd.campuscoffee.data.persistence.AddressEntity;
import de.seuhd.campuscoffee.data.persistence.PosEntity;
import de.seuhd.campuscoffee.domain.exceptions.NonCafeAmenityException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeMissingFieldsException;
import de.seuhd.campuscoffee.domain.model.CampusType;
import de.seuhd.campuscoffee.domain.model.PosType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Mapper that converts OSM node data to a PosEntity.
 * <p>
 * This mapper translates OpenStreetMap node tags into POS entity fields according to business rules.
 * It validates that the amenity is "cafe" and extracts required address fields.
 * <p>
 * Tag mapping:
 * <ul>
 *   <li>{@code name} → {@code PosEntity.name}</li>
 *   <li>{@code description} → {@code PosEntity.description} (falls back to name if missing)</li>
 *   <li>{@code amenity=cafe} → {@code PosEntity.type = CAFE}</li>
 *   <li>{@code addr:street} → {@code AddressEntity.street}</li>
 *   <li>{@code addr:housenumber} → {@code AddressEntity.houseNumber} (parsed with suffix)</li>
 *   <li>{@code addr:postcode} → {@code AddressEntity.postalCode}</li>
 *   <li>{@code addr:city} → {@code AddressEntity.city}</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OsmMapper {

    /**
     * Maps OSM node data to a PosEntity.
     * <p>
     * This method performs the following steps:
     * <ol>
     *   <li>Validates that amenity is "cafe" (if present)</li>
     *   <li>Extracts and validates required fields (name, address)</li>
     *   <li>Creates and populates a PosEntity with the mapped data</li>
     * </ol>
     *
     * @param lat the latitude coordinate (may be null, currently not used)
     * @param lon the longitude coordinate (may be null, currently not used)
     * @param tags the OSM tags map containing node metadata; must not be null
     * @return a fully populated PosEntity; never null
     * @throws NonCafeAmenityException if amenity tag exists and is not "cafe"
     * @throws OsmNodeMissingFieldsException if required fields (name, address) are missing or invalid
     */
    @NonNull
    public PosEntity mapToPosEntity(@Nullable Double lat, @Nullable Double lon, @NonNull Map<String, String> tags)
            throws NonCafeAmenityException, OsmNodeMissingFieldsException {
        log.debug("Mapping OSM node to PosEntity");

        validateAmenity(tags);
        String name = extractName(tags);
        String description = extractDescription(tags, name);
        AddressEntity address = extractAddress(tags);

        PosEntity posEntity = new PosEntity();
        posEntity.setName(name);
        posEntity.setDescription(description);
        posEntity.setType(PosType.CAFE);
        posEntity.setCampus(CampusType.ALTSTADT); // Default campus
        posEntity.setAddress(address);

        return posEntity;
    }

    /**
     * Validates that the amenity tag is either missing or set to "cafe".
     *
     * @param tags the OSM tags map
     * @throws NonCafeAmenityException if amenity exists and is not "cafe"
     */
    private void validateAmenity(@NonNull Map<String, String> tags) throws NonCafeAmenityException {
        String amenity = getTag(tags, "amenity");
        if (amenity != null && !"cafe".equals(amenity)) {
            throw new NonCafeAmenityException(amenity);
        }
    }

    /**
     * Extracts and validates the name tag (required field).
     *
     * @param tags the OSM tags map
     * @return the trimmed name; never null or empty
     * @throws OsmNodeMissingFieldsException if name is missing or empty
     */
    @NonNull
    private String extractName(@NonNull Map<String, String> tags) throws OsmNodeMissingFieldsException {
        String name = getTag(tags, "name");
        if (name == null || name.trim().isEmpty()) {
            throw new OsmNodeMissingFieldsException(0L);
        }
        return name.trim();
    }

    /**
     * Extracts the description tag, falling back to name if missing.
     *
     * @param tags the OSM tags map
     * @param name the name to use as fallback
     * @return the description or name if description is missing
     */
    @NonNull
    private String extractDescription(@NonNull Map<String, String> tags, @NonNull String name) {
        return getTagOrDefault(tags, "description", name);
    }

    /**
     * Extracts and validates address fields from tags.
     *
     * @param tags the OSM tags map
     * @return a populated AddressEntity; never null
     * @throws OsmNodeMissingFieldsException if required address fields are missing
     */
    @NonNull
    private AddressEntity extractAddress(@NonNull Map<String, String> tags) throws OsmNodeMissingFieldsException {
        String street = getTag(tags, "addr:street");
        String houseNumber = getTag(tags, "addr:housenumber");
        String postalCodeStr = getTag(tags, "addr:postcode");
        String city = getTag(tags, "addr:city");

        validateAddressFields(street, houseNumber, postalCodeStr, city);

        AddressEntity address = new AddressEntity();
        address.setStreet(street.trim());
        address.setCity(city.trim());
        address.setPostalCode(parsePostalCode(postalCodeStr));
        parseHouseNumber(houseNumber.trim(), address);

        return address;
    }

    /**
     * Validates that all required address fields are present and non-empty.
     *
     * @param street the street name
     * @param houseNumber the house number
     * @param postalCodeStr the postal code as string
     * @param city the city name
     * @throws OsmNodeMissingFieldsException if any field is missing or empty
     */
    private void validateAddressFields(String street, String houseNumber, String postalCodeStr, String city)
            throws OsmNodeMissingFieldsException {
        if (street == null || street.trim().isEmpty() ||
            houseNumber == null || houseNumber.trim().isEmpty() ||
            postalCodeStr == null || postalCodeStr.trim().isEmpty() ||
            city == null || city.trim().isEmpty()) {
            throw new OsmNodeMissingFieldsException(0L);
        }
    }

    /**
     * Parses postal code string to integer.
     *
     * @param postalCodeStr the postal code as string
     * @return the parsed postal code
     * @throws OsmNodeMissingFieldsException if postal code is invalid
     */
    @NonNull
    private Integer parsePostalCode(@NonNull String postalCodeStr) throws OsmNodeMissingFieldsException {
        try {
            return Integer.parseInt(postalCodeStr.trim());
        } catch (NumberFormatException e) {
            log.warn("Invalid postal code '{}'", postalCodeStr);
            throw new OsmNodeMissingFieldsException(0L);
        }
    }

    /**
     * Gets a tag value, returning null if not present.
     */
    @Nullable
    private String getTag(@NonNull Map<String, String> tags, @NonNull String key) {
        return tags.get(key);
    }

    /**
     * Gets a tag value, returning default if not present.
     */
    @NonNull
    private String getTagOrDefault(@NonNull Map<String, String> tags, @NonNull String key, @NonNull String defaultValue) {
        String value = tags.get(key);
        return (value != null && !value.trim().isEmpty()) ? value.trim() : defaultValue;
    }

    /**
     * Parses house number string into numeric and suffix parts.
     * Examples: "21" -> 21, null; "21a" -> 21, 'a'
     */
    private void parseHouseNumber(@NonNull String houseNumber, @NonNull AddressEntity address) {
        String numericPart = houseNumber.replaceAll("[^0-9]", "");
        String suffixPart = houseNumber.replaceAll("[0-9]", "");

        if (!numericPart.isEmpty()) {
            address.setHouseNumber(Integer.parseInt(numericPart));
        } else {
            address.setHouseNumber(null);
        }

        if (!suffixPart.isEmpty()) {
            address.setHouseNumberSuffix(suffixPart.charAt(0));
        } else {
            address.setHouseNumberSuffix(null);
        }
    }
}

