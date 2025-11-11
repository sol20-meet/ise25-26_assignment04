package de.seuhd.campuscoffee.api.controller;

import de.seuhd.campuscoffee.api.dtos.OsmImportPosDto;
import de.seuhd.campuscoffee.api.service.OsmImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Controller for handling OSM import-related API requests.
 */
@Controller
@RequestMapping("/api/osm")
@RequiredArgsConstructor
public class OsmImportController {
    private final OsmImportService osmImportService;

    /**
     * Imports a Point-of-Sale (POS) from an OpenStreetMap node ID.
     * <p>
     * This endpoint fetches the OSM node XML, parses it, and creates or updates a POS entity.
     * The operation is idempotent: importing the same node twice will update the existing POS
     * if it has the same (name, street, houseNumber, city) combination.
     * </p>
     * <p>
     * The endpoint validates that the OSM node has {@code amenity=cafe} and extracts
     * required fields (name, address) from OSM tags.
     * </p>
     *
     * @param nodeId the OpenStreetMap node ID (must be a positive number)
     * @return ResponseEntity with the created or updated POS DTO:
     *         HTTP 201 Created for a newly created POS,
     *         HTTP 200 OK for an updated existing POS.
     *         Error responses: 400 (invalid ID), 404 (node not found),
     *         422 (non-cafe amenity), 502 (network/parse errors)
     */
    @PostMapping("/import/node/{nodeId}")
    public ResponseEntity<OsmImportPosDto> importNode(@PathVariable Long nodeId) {
        // Node ID validation is handled by the service layer
        // If nodeId cannot be parsed to Long, Spring will return 400 automatically
        OsmImportPosDto posDto = osmImportService.importNode(nodeId);
        
        HttpStatus status = posDto.created() ? HttpStatus.CREATED : HttpStatus.OK;
        
        URI location = getLocation(posDto.id());
        return ResponseEntity
                .status(status)
                .location(location != null ? location : ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/pos").build().toUri())
                .body(posDto);
    }

    /**
     * Builds the location URI for a newly created resource.
     * @param resourceId the ID of the created resource
     * @return the location URI
     */
    private URI getLocation(Long resourceId) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/pos/{id}")
                .buildAndExpand(resourceId)
                .toUri();
    }
}

