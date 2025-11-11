package de.seuhd.campuscoffee.api.service;

import de.seuhd.campuscoffee.api.dtos.OsmImportPosDto;
import org.jspecify.annotations.NonNull;

/**
 * Service for importing POS from OpenStreetMap nodes.
 */
public interface OsmImportService {
    /**
     * Imports a POS from an OpenStreetMap node ID.
     *
     * @param nodeId the OSM node ID
     * @return the imported POS DTO with created flag
     */
    @NonNull OsmImportPosDto importNode(@NonNull Long nodeId);
}

