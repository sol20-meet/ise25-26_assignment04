package de.seuhd.campuscoffee.data.impl.osmimport;

import de.seuhd.campuscoffee.data.persistence.PosEntity;
import de.seuhd.campuscoffee.domain.exceptions.ExternalServiceException;
import de.seuhd.campuscoffee.domain.exceptions.NonCafeAmenityException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeMissingFieldsException;
import de.seuhd.campuscoffee.domain.model.CampusType;
import de.seuhd.campuscoffee.domain.model.PosType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for OsmMapper.
 */
class OsmMapperTest {
    private OsmMapper osmMapper;
    private OsmParser osmParser;

    @BeforeEach
    void setUp() {
        osmMapper = new OsmMapper();
        osmParser = new OsmParser();
    }

    @Test
    void mapsBasicCafeFields_WithFixtureData() throws IOException, OsmNodeMissingFieldsException, NonCafeAmenityException, ExternalServiceException, URISyntaxException {
        // Given - load and parse XML fixture
        String xml = loadFixture("osm-node-5589879349.xml");
        OsmParser.ParsedOsmNode parsedNode = osmParser.parseNodeXml(xml, 5589879349L);

        // When
        PosEntity posEntity = osmMapper.mapToPosEntity(parsedNode.lat(), parsedNode.lon(), parsedNode.tags());

        // Then - assert Pos fields
        assertThat(posEntity).isNotNull();
        assertThat(posEntity.getName()).isEqualTo("RADA Coffee & Rösterei");
        assertThat(posEntity.getDescription()).isEqualTo("RADA Coffee & Rösterei"); // Uses name as fallback
        assertThat(posEntity.getType()).isEqualTo(PosType.CAFE);
        assertThat(posEntity.getCampus()).isEqualTo(CampusType.ALTSTADT); // Default
        
        // Address fields
        assertThat(posEntity.getAddress()).isNotNull();
        assertThat(posEntity.getAddress().getStreet()).isEqualTo("Untere Straße");
        assertThat(posEntity.getAddress().getHouseNumber()).isEqualTo(21);
        assertThat(posEntity.getAddress().getHouseNumberSuffix()).isNull();
        assertThat(posEntity.getAddress().getPostalCode()).isEqualTo(69117);
        assertThat(posEntity.getAddress().getCity()).isEqualTo("Heidelberg");
    }
    
    /**
     * Loads a test fixture file from the classpath.
     *
     * @param filename the filename relative to src/test/resources
     * @return the file contents as a string
     * @throws IOException if the file cannot be read
     * @throws URISyntaxException if the resource URI is invalid
     */
    private String loadFixture(String filename) throws IOException, URISyntaxException {
        var resource = getClass().getClassLoader().getResource(filename);
        if (resource == null) {
            throw new IOException("Fixture file not found: " + filename);
        }
        return Files.readString(Paths.get(resource.toURI()));
    }

    @Test
    void mapsBasicCafeFields() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        tags.put("name", "Test Café");
        tags.put("description", "A test café");
        tags.put("addr:street", "Test Street");
        tags.put("addr:housenumber", "123");
        tags.put("addr:postcode", "69117");
        tags.put("addr:city", "Heidelberg");

        // When
        PosEntity posEntity = osmMapper.mapToPosEntity(49.4083, 8.6908, tags);

        // Then
        assertThat(posEntity).isNotNull();
        assertThat(posEntity.getName()).isEqualTo("Test Café");
        assertThat(posEntity.getDescription()).isEqualTo("A test café");
        assertThat(posEntity.getType()).isEqualTo(PosType.CAFE);
        assertThat(posEntity.getAddress()).isNotNull();
        assertThat(posEntity.getAddress().getStreet()).isEqualTo("Test Street");
        assertThat(posEntity.getAddress().getHouseNumber()).isEqualTo(123);
        assertThat(posEntity.getAddress().getHouseNumberSuffix()).isNull();
        assertThat(posEntity.getAddress().getPostalCode()).isEqualTo(69117);
        assertThat(posEntity.getAddress().getCity()).isEqualTo("Heidelberg");
    }

    @Test
    void mapsBasicCafeFields_WithHouseNumberSuffix() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        tags.put("name", "Test Café");
        tags.put("addr:street", "Test Street");
        tags.put("addr:housenumber", "21a");
        tags.put("addr:postcode", "69117");
        tags.put("addr:city", "Heidelberg");

        // When
        PosEntity posEntity = osmMapper.mapToPosEntity(49.4083, 8.6908, tags);

        // Then
        assertThat(posEntity.getAddress().getHouseNumber()).isEqualTo(21);
        assertThat(posEntity.getAddress().getHouseNumberSuffix()).isEqualTo('a');
    }

    @Test
    void mapsBasicCafeFields_WithMissingDescription_UsesName() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        tags.put("name", "Test Café");
        tags.put("addr:street", "Test Street");
        tags.put("addr:housenumber", "123");
        tags.put("addr:postcode", "69117");
        tags.put("addr:city", "Heidelberg");
        // description is missing

        // When
        PosEntity posEntity = osmMapper.mapToPosEntity(49.4083, 8.6908, tags);

        // Then
        assertThat(posEntity.getDescription()).isEqualTo("Test Café");
    }

    @Test
    void mapsBasicCafeFields_WithNonCafeAmenity_ThrowsException() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "restaurant");
        tags.put("name", "Test Restaurant");

        // When/Then
        assertThatThrownBy(() -> osmMapper.mapToPosEntity(49.4083, 8.6908, tags))
                .isInstanceOf(NonCafeAmenityException.class)
                .hasMessageContaining("amenity='restaurant'");
    }

    @Test
    void mapsBasicCafeFields_WithMissingName_ThrowsException() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        // name is missing

        // When/Then
        assertThatThrownBy(() -> osmMapper.mapToPosEntity(49.4083, 8.6908, tags))
                .isInstanceOf(OsmNodeMissingFieldsException.class);
    }

    @Test
    void mapsBasicCafeFields_WithMissingAddressFields_ThrowsException() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        tags.put("name", "Test Café");
        // address fields are missing

        // When/Then
        assertThatThrownBy(() -> osmMapper.mapToPosEntity(49.4083, 8.6908, tags))
                .isInstanceOf(OsmNodeMissingFieldsException.class);
    }

    @Test
    void mapsBasicCafeFields_WithNoAmenity_AllowsCafe() {
        // Given - no amenity tag, should default to allowing (since requirement says "if amenity exists and is not cafe")
        Map<String, String> tags = new HashMap<>();
        tags.put("name", "Test Café");
        tags.put("addr:street", "Test Street");
        tags.put("addr:housenumber", "123");
        tags.put("addr:postcode", "69117");
        tags.put("addr:city", "Heidelberg");

        // When
        PosEntity posEntity = osmMapper.mapToPosEntity(49.4083, 8.6908, tags);

        // Then
        assertThat(posEntity).isNotNull();
        assertThat(posEntity.getType()).isEqualTo(PosType.CAFE);
    }
}

