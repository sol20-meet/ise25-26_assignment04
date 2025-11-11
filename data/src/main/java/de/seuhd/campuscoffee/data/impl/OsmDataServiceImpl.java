package de.seuhd.campuscoffee.data.impl;

import de.seuhd.campuscoffee.data.impl.osmimport.OsmClient;
import de.seuhd.campuscoffee.data.impl.osmimport.OsmParser;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeNotFoundException;
import de.seuhd.campuscoffee.domain.model.OsmNode;
import de.seuhd.campuscoffee.domain.ports.OsmDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

/**
 * OSM import service.
 * Fetches and parses OpenStreetMap node data.
 */
@Service
@RequiredArgsConstructor
@Slf4j
class OsmDataServiceImpl implements OsmDataService {
    private final OsmClient osmClient;
    private final OsmParser osmParser;

    @Override
    public @NonNull OsmNode fetchNode(@NonNull Long nodeId) throws OsmNodeNotFoundException {
        log.info("Fetching OSM node {} from API", nodeId);
        
        try {
            // Fetch XML from OSM API
            String xmlContent = osmClient.fetchNodeXml(nodeId);
            
            // Parse XML to extract node data
            OsmParser.ParsedOsmNode parsedNode = osmParser.parseNodeXml(xmlContent, nodeId);
            
            // Convert to domain model
            return OsmNode.builder()
                    .nodeId(parsedNode.nodeId())
                    .lat(parsedNode.lat())
                    .lon(parsedNode.lon())
                    .tags(parsedNode.tags())
                    .build();
        } catch (OsmNodeNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error fetching OSM node {}: {}", nodeId, e.getMessage(), e);
            throw new OsmNodeNotFoundException(nodeId);
        }
    }
}
