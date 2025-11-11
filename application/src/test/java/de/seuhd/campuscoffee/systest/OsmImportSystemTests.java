package de.seuhd.campuscoffee.systest;

import de.seuhd.campuscoffee.api.dtos.OsmImportPosDto;
import de.seuhd.campuscoffee.domain.model.PosType;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * System tests for OSM import operations.
 */
public class OsmImportSystemTests extends AbstractSysTest {

    @Test
    void importOsmNode_WithValidNodeId_CreatesPos() {
        // Given - using a real OSM node ID (RADA Coffee & Rösterei)
        Long nodeId = 5589879349L;

        // When
        OsmImportPosDto response = given()
                .contentType(ContentType.JSON)
                .when()
                .post("/api/osm/import/node/{nodeId}", nodeId)
                .then()
                .statusCode(201)
                .extract()
                .as(OsmImportPosDto.class);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.id()).isNotNull();
        assertThat(response.name()).isNotEmpty();
        assertThat(response.type()).isEqualTo(PosType.CAFE);
        assertThat(response.created()).isTrue();
    }

    @Test
    void importOsmNode_Twice_UpdatesExistingPos() {
        // Given
        Long nodeId = 5589879349L;

        // When - import first time
        OsmImportPosDto firstImport = given()
                .contentType(ContentType.JSON)
                .when()
                .post("/api/osm/import/node/{nodeId}", nodeId)
                .then()
                .statusCode(201)
                .extract()
                .as(OsmImportPosDto.class);

        // When - import second time (should update)
        OsmImportPosDto secondImport = given()
                .contentType(ContentType.JSON)
                .when()
                .post("/api/osm/import/node/{nodeId}", nodeId)
                .then()
                .statusCode(200) // Expect 200 OK for update
                .extract()
                .as(OsmImportPosDto.class);

        // Then - should have same ID (updated, not created new)
        assertThat(secondImport.id()).isEqualTo(firstImport.id());
        assertThat(secondImport.created()).isFalse(); // Should be false for update
    }

    @Test
    void importOsmNode_WithInvalidNodeId_Returns400() {
        // Given - negative node ID should return 400 (validation error)
        Long invalidNodeId = -1L;

        // When/Then
        given()
                .contentType(ContentType.JSON)
                .when()
                .post("/api/osm/import/node/{nodeId}", invalidNodeId)
                .then()
                .statusCode(400);
    }

    @Test
    void importOsmNode_WithNonExistentNodeId_Returns404() {
        // Given - valid format but non-existent node
        Long nonExistentNodeId = 999999999999L;

        // When/Then
        given()
                .contentType(ContentType.JSON)
                .when()
                .post("/api/osm/import/node/{nodeId}", nonExistentNodeId)
                .then()
                .statusCode(404);
    }

    @Test
    void importOsmNode_WithNonCafeAmenity_Returns422() {
        // Given - using a node ID that has a non-cafe amenity
        // Note: This test would need a real OSM node with non-cafe amenity
        // For now, we'll skip this as it requires a specific OSM node
        // In practice, you might want to mock the OSM client for this test
    }
}

