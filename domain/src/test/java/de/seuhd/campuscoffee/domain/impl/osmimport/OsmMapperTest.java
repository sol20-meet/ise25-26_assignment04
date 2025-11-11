package de.seuhd.campuscoffee.domain.impl.osmimport;

import de.seuhd.campuscoffee.domain.exceptions.NonCafeAmenityException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeMissingFieldsException;
import de.seuhd.campuscoffee.domain.model.CampusType;
import de.seuhd.campuscoffee.domain.model.OsmNode;
import de.seuhd.campuscoffee.domain.model.Pos;
import de.seuhd.campuscoffee.domain.model.PosType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for OsmMapper.
 */
class OsmMapperTest {
    private OsmMapper osmMapper;

    @BeforeEach
    void setUp() {
        osmMapper = new OsmMapper();
    }

    @Test
    void mapToPos_WithValidCafeNode_ReturnsPos() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        tags.put("name", "Test Café");
        tags.put("description", "A test café");
        tags.put("addr:street", "Test Street");
        tags.put("addr:housenumber", "123");
        tags.put("addr:postcode", "69117");
        tags.put("addr:city", "Heidelberg");

        OsmNode osmNode = OsmNode.builder()
                .nodeId(12345L)
                .lat(49.4083)
                .lon(8.6908)
                .tags(tags)
                .build();

        // When
        Pos pos = osmMapper.mapToPos(osmNode);

        // Then
        assertThat(pos).isNotNull();
        assertThat(pos.name()).isEqualTo("Test Café");
        assertThat(pos.description()).isEqualTo("A test café");
        assertThat(pos.type()).isEqualTo(PosType.CAFE);
        assertThat(pos.campus()).isEqualTo(CampusType.ALTSTADT);
        assertThat(pos.street()).isEqualTo("Test Street");
        assertThat(pos.houseNumber()).isEqualTo("123");
        assertThat(pos.postalCode()).isEqualTo(69117);
        assertThat(pos.city()).isEqualTo("Heidelberg");
    }

    @Test
    void mapToPos_WithNonCafeAmenity_ThrowsNonCafeAmenityException() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "restaurant");
        tags.put("name", "Test Restaurant");

        OsmNode osmNode = OsmNode.builder()
                .nodeId(12345L)
                .tags(tags)
                .build();

        // When/Then
        assertThatThrownBy(() -> osmMapper.mapToPos(osmNode))
                .isInstanceOf(NonCafeAmenityException.class)
                .hasMessageContaining("amenity='restaurant'");
    }

    @Test
    void mapToPos_WithMissingName_ThrowsOsmNodeMissingFieldsException() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        // name is missing

        OsmNode osmNode = OsmNode.builder()
                .nodeId(12345L)
                .tags(tags)
                .build();

        // When/Then
        assertThatThrownBy(() -> osmMapper.mapToPos(osmNode))
                .isInstanceOf(OsmNodeMissingFieldsException.class);
    }

    @Test
    void mapToPos_WithMissingAddressFields_ThrowsOsmNodeMissingFieldsException() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        tags.put("name", "Test Café");
        // address fields are missing

        OsmNode osmNode = OsmNode.builder()
                .nodeId(12345L)
                .tags(tags)
                .build();

        // When/Then
        assertThatThrownBy(() -> osmMapper.mapToPos(osmNode))
                .isInstanceOf(OsmNodeMissingFieldsException.class);
    }

    @Test
    void mapToPos_WithInvalidPostalCode_ThrowsOsmNodeMissingFieldsException() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        tags.put("name", "Test Café");
        tags.put("addr:street", "Test Street");
        tags.put("addr:housenumber", "123");
        tags.put("addr:postcode", "invalid");
        tags.put("addr:city", "Heidelberg");

        OsmNode osmNode = OsmNode.builder()
                .nodeId(12345L)
                .tags(tags)
                .build();

        // When/Then
        assertThatThrownBy(() -> osmMapper.mapToPos(osmNode))
                .isInstanceOf(OsmNodeMissingFieldsException.class);
    }

    @Test
    void mapToPos_WithNoAmenity_AllowsCafe() {
        // Given - no amenity tag, should default to allowing (since requirement says "if amenity exists and is not cafe")
        Map<String, String> tags = new HashMap<>();
        tags.put("name", "Test Café");
        tags.put("addr:street", "Test Street");
        tags.put("addr:housenumber", "123");
        tags.put("addr:postcode", "69117");
        tags.put("addr:city", "Heidelberg");

        OsmNode osmNode = OsmNode.builder()
                .nodeId(12345L)
                .tags(tags)
                .build();

        // When
        Pos pos = osmMapper.mapToPos(osmNode);

        // Then
        assertThat(pos).isNotNull();
        assertThat(pos.type()).isEqualTo(PosType.CAFE);
    }

    @Test
    void mapToPos_WithHouseNumberSuffix_HandlesCorrectly() {
        // Given
        Map<String, String> tags = new HashMap<>();
        tags.put("amenity", "cafe");
        tags.put("name", "Test Café");
        tags.put("addr:street", "Test Street");
        tags.put("addr:housenumber", "21a");
        tags.put("addr:postcode", "69117");
        tags.put("addr:city", "Heidelberg");

        OsmNode osmNode = OsmNode.builder()
                .nodeId(12345L)
                .tags(tags)
                .build();

        // When
        Pos pos = osmMapper.mapToPos(osmNode);

        // Then
        assertThat(pos.houseNumber()).isEqualTo("21a");
    }
}

