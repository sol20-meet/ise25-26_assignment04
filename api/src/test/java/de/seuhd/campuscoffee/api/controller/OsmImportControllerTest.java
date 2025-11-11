package de.seuhd.campuscoffee.api.controller;

import de.seuhd.campuscoffee.api.dtos.OsmImportPosDto;
import de.seuhd.campuscoffee.api.exceptions.GlobalExceptionHandler;
import de.seuhd.campuscoffee.api.service.OsmImportService;
import de.seuhd.campuscoffee.domain.model.CampusType;
import de.seuhd.campuscoffee.domain.model.PosType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * WebMvcTest for OsmImportController.
 * Note: In a multi-module setup, this test may require additional configuration.
 * For full integration testing, use OsmImportSystemTests in the application module.
 */
@org.junit.jupiter.api.Disabled("Requires Spring Boot application context - use system tests in application module instead")
@WebMvcTest(controllers = OsmImportController.class)
@Import(GlobalExceptionHandler.class)
class OsmImportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OsmImportService osmImportService;

    @Test
    void importNode_WithValidCafeNode_Returns201AndCreatedPos() throws Exception {
        // Given - using fixture data (RADA Coffee & Rösterei)
        Long nodeId = 5589879349L;
        OsmImportPosDto posDto = OsmImportPosDto.builder()
                .id(1L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .name("RADA Coffee & Rösterei")
                .description("RADA Coffee & Rösterei")
                .type(PosType.CAFE)
                .campus(CampusType.ALTSTADT)
                .street("Untere Straße")
                .houseNumber("21")
                .postalCode(69117)
                .city("Heidelberg")
                .created(true)
                .build();

        when(osmImportService.importNode(anyLong())).thenReturn(posDto);

        // When/Then
        mockMvc.perform(post("/api/osm/import/node/{nodeId}", nodeId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("RADA Coffee & Rösterei"))
                .andExpect(jsonPath("$.type").value("CAFE"))
                .andExpect(jsonPath("$.street").value("Untere Straße"))
                .andExpect(jsonPath("$.houseNumber").value("21"))
                .andExpect(jsonPath("$.postalCode").value(69117))
                .andExpect(jsonPath("$.city").value("Heidelberg"))
                .andExpect(jsonPath("$.created").value(true))
                .andExpect(header().exists("Location"));
    }

    @Test
    void importNode_WithUpdatedPos_Returns200() throws Exception {
        // Given
        Long nodeId = 5589879349L;
        OsmImportPosDto posDto = OsmImportPosDto.builder()
                .id(1L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .name("RADA Coffee & Rösterei")
                .description("RADA Coffee & Rösterei")
                .type(PosType.CAFE)
                .campus(CampusType.ALTSTADT)
                .street("Untere Straße")
                .houseNumber("21")
                .postalCode(69117)
                .city("Heidelberg")
                .created(false) // updated, not created
                .build();

        when(osmImportService.importNode(anyLong())).thenReturn(posDto);

        // When/Then
        mockMvc.perform(post("/api/osm/import/node/{nodeId}", nodeId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.created").value(false));
    }

    @Test
    void importNode_WithRestaurantAmenity_Returns422() throws Exception {
        // Given - service throws UnsupportedOperationException for restaurant amenity
        Long nodeId = 1234567890L;
        when(osmImportService.importNode(anyLong()))
                .thenThrow(new UnsupportedOperationException("Unsupported amenity: restaurant"));

        // When/Then
        mockMvc.perform(post("/api/osm/import/node/{nodeId}", nodeId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.statusCode").value(422))
                .andExpect(jsonPath("$.message").value("Unsupported amenity: restaurant"));
    }
}

