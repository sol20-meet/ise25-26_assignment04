package de.seuhd.campuscoffee.data.impl.osmimport;

import de.seuhd.campuscoffee.domain.exceptions.ExternalServiceException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for OsmParser.
 */
class OsmParserTest {
    private OsmParser osmParser;

    @BeforeEach
    void setUp() {
        osmParser = new OsmParser();
    }

    @Test
    void parseNodeXml_WithValidCafeXml_ReturnsParsedNode() throws OsmNodeNotFoundException, ExternalServiceException, IOException, URISyntaxException {
        // Given - load XML fixture
        String xml = loadFixture("osm-node-5589879349.xml");
        Long nodeId = 5589879349L;

        // When
        OsmParser.ParsedOsmNode result = osmParser.parseNodeXml(xml, nodeId);

        // Then - assert lat/lon
        assertThat(result).isNotNull();
        assertThat(result.nodeId()).isEqualTo(nodeId);
        assertThat(result.lat()).isEqualTo(49.4083);
        assertThat(result.lon()).isEqualTo(8.6908);
        
        // Then - assert tag map size
        assertThat(result.tags()).hasSize(9);
        
        // Then - assert keys present
        assertThat(result.tags()).containsKey("amenity");
        assertThat(result.tags()).containsKey("name");
        assertThat(result.tags()).containsKey("addr:street");
        assertThat(result.tags()).containsKey("addr:housenumber");
        assertThat(result.tags()).containsKey("addr:postcode");
        assertThat(result.tags()).containsKey("addr:city");
        assertThat(result.tags()).containsKey("website");
        assertThat(result.tags()).containsKey("opening_hours");
        assertThat(result.tags()).containsKey("phone");
        
        // Then - assert values
        assertThat(result.tags().get("amenity")).isEqualTo("cafe");
        assertThat(result.tags().get("name")).isEqualTo("RADA Coffee & Rösterei");
        assertThat(result.tags().get("addr:street")).isEqualTo("Untere Straße");
        assertThat(result.tags().get("addr:housenumber")).isEqualTo("21");
        assertThat(result.tags().get("addr:postcode")).isEqualTo("69117");
        assertThat(result.tags().get("addr:city")).isEqualTo("Heidelberg");
        assertThat(result.tags().get("website")).isEqualTo("https://www.rada-coffee.de");
        assertThat(result.tags().get("opening_hours")).isEqualTo("Mo-Fr 08:00-18:00; Sa 09:00-17:00");
        assertThat(result.tags().get("phone")).isEqualTo("+49 6221 123456");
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
    void parseNodeXml_WithNoNode_ThrowsOsmNodeNotFoundException() {
        // Given
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <osm version="0.6" generator="test">
                </osm>
                """;

        // When/Then
        assertThatThrownBy(() -> osmParser.parseNodeXml(xml, 12345L))
                .isInstanceOf(OsmNodeNotFoundException.class);
    }

    @Test
    void parseNodeXml_WithInvalidRoot_ThrowsOsmNodeNotFoundException() {
        // Given
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <invalid version="0.6">
                </invalid>
                """;

        // When/Then
        assertThatThrownBy(() -> osmParser.parseNodeXml(xml, 12345L))
                .isInstanceOf(OsmNodeNotFoundException.class);
    }

    @Test
    void parseNodeXml_WithMissingCoordinates_ReturnsNullCoordinates() throws OsmNodeNotFoundException {
        // Given
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <osm version="0.6" generator="test">
                    <node id="12345" version="1">
                        <tag k="name" v="Test"/>
                    </node>
                </osm>
                """;

        // When
        OsmParser.ParsedOsmNode result = osmParser.parseNodeXml(xml, 12345L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.lat()).isNull();
        assertThat(result.lon()).isNull();
    }

    @Test
    void parseNodeXml_WithMultipleTags_ParsesAllTags() throws OsmNodeNotFoundException {
        // Given
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <osm version="0.6" generator="test">
                    <node id="12345" lat="49.4083" lon="8.6908" version="1">
                        <tag k="amenity" v="cafe"/>
                        <tag k="name" v="Test Café"/>
                        <tag k="website" v="https://example.com"/>
                        <tag k="opening_hours" v="Mo-Fr 08:00-18:00"/>
                        <tag k="phone" v="+49 6221 123456"/>
                    </node>
                </osm>
                """;

        // When
        OsmParser.ParsedOsmNode result = osmParser.parseNodeXml(xml, 12345L);

        // Then
        assertThat(result.tags()).hasSize(5);
        assertThat(result.tags().get("amenity")).isEqualTo("cafe");
        assertThat(result.tags().get("name")).isEqualTo("Test Café");
        assertThat(result.tags().get("website")).isEqualTo("https://example.com");
        assertThat(result.tags().get("opening_hours")).isEqualTo("Mo-Fr 08:00-18:00");
        assertThat(result.tags().get("phone")).isEqualTo("+49 6221 123456");
    }

    @Test
    void parseNodeXml_WithInvalidLatLon_ReturnsNull() throws OsmNodeNotFoundException {
        // Given
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <osm version="0.6" generator="test">
                    <node id="12345" lat="invalid" lon="invalid" version="1">
                        <tag k="name" v="Test"/>
                    </node>
                </osm>
                """;

        // When
        OsmParser.ParsedOsmNode result = osmParser.parseNodeXml(xml, 12345L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.lat()).isNull();
        assertThat(result.lon()).isNull();
    }
}

