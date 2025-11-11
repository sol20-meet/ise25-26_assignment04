package de.seuhd.campuscoffee.api.service.impl;

import de.seuhd.campuscoffee.api.dtos.OsmImportPosDto;
import de.seuhd.campuscoffee.api.service.OsmImportService;
import de.seuhd.campuscoffee.data.impl.osmimport.OsmClient;
import de.seuhd.campuscoffee.data.impl.osmimport.OsmParser;
import de.seuhd.campuscoffee.data.impl.osmimport.OsmMapper;
import de.seuhd.campuscoffee.data.persistence.AddressEntity;
import de.seuhd.campuscoffee.data.persistence.PosEntity;
import de.seuhd.campuscoffee.data.persistence.PosRepository;
import de.seuhd.campuscoffee.domain.exceptions.ExternalServiceException;
import de.seuhd.campuscoffee.domain.exceptions.InvalidNodeIdException;
import de.seuhd.campuscoffee.domain.exceptions.NonCafeAmenityException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeMissingFieldsException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

/**
 * Implementation of OSM import service.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OsmImportServiceImpl implements OsmImportService {
    private final OsmClient osmClient;
    private final OsmParser osmParser;
    private final OsmMapper osmMapper;
    private final PosRepository posRepository;

    @Override
    public @NonNull OsmImportPosDto importNode(@NonNull Long nodeId) {
        log.info("Importing OSM node {}", nodeId);

        // Validate node ID
        validateNodeId(nodeId);

        // Fetch OSM node XML (throws ExternalServiceException on network/parse errors)
        String xml = osmClient.fetchNodeXml(nodeId);
        
        // Parse XML (throws ExternalServiceException on parse errors)
        OsmParser.ParsedOsmNode parsedNode = osmParser.parseNodeXml(xml, nodeId);

        // Check amenity before mapping
        Map<String, String> tags = parsedNode.tags();
        String amenity = tags.get("amenity");
        if (amenity != null && !"cafe".equals(amenity)) {
            throw new UnsupportedOperationException("Unsupported amenity: " + amenity);
        }

        // Map tags to PosEntity
        PosEntity posEntity = osmMapper.mapToPosEntity(parsedNode.lat(), parsedNode.lon(), tags);

        // Lookup existing POS via repository using (name, street, houseNumber, city)
        // Note: extractAddress() always returns non-null AddressEntity (throws if invalid)
        AddressEntity address = posEntity.getAddress();
        String houseNumberStr = address.getHouseNumber() != null 
                ? address.getHouseNumber().toString() 
                : "";
        if (address.getHouseNumberSuffix() != null) {
            houseNumberStr += address.getHouseNumberSuffix();
        }
        
        Optional<PosEntity> existing = posRepository.findFirstByNameAndStreetAndHouseNumberAndCity(
                posEntity.getName(),
                address.getStreet(),
                houseNumberStr,
                address.getCity()
        );

        // Update existing or create new
        boolean created = existing.isEmpty();
        PosEntity saved;
        if (existing.isPresent()) {
            // Update existing
            PosEntity existingEntity = existing.get();
            posEntity.setId(existingEntity.getId());
            posEntity.setCreatedAt(existingEntity.getCreatedAt());
            saved = posRepository.saveAndFlush(posEntity);
            log.info("Updated existing POS with ID {}", saved.getId());
        } else {
            // Create new
            saved = posRepository.saveAndFlush(posEntity);
            log.info("Created new POS with ID {}", saved.getId());
        }

        // Return PosDto with created = (existing == null)
        return toDto(saved, created);
    }

    /**
     * Validates that the node ID is valid (positive, non-null).
     *
     * @param nodeId the node ID to validate
     * @throws InvalidNodeIdException if the node ID is invalid
     */
    private void validateNodeId(@NonNull Long nodeId) {
        if (nodeId == null) {
            throw new InvalidNodeIdException("Node ID cannot be null");
        }
        if (nodeId <= 0) {
            throw new InvalidNodeIdException(nodeId);
        }
    }

    private OsmImportPosDto toDto(PosEntity entity, boolean created) {
        String houseNumber = "";
        if (entity.getAddress() != null && entity.getAddress().getHouseNumber() != null) {
            houseNumber = entity.getAddress().getHouseNumber().toString();
            if (entity.getAddress().getHouseNumberSuffix() != null) {
                houseNumber += entity.getAddress().getHouseNumberSuffix();
            }
        }
        
        return OsmImportPosDto.builder()
                .id(entity.getId())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .name(entity.getName())
                .description(entity.getDescription())
                .type(entity.getType())
                .campus(entity.getCampus())
                .street(entity.getAddress() != null ? entity.getAddress().getStreet() : "")
                .houseNumber(houseNumber)
                .postalCode(entity.getAddress() != null ? entity.getAddress().getPostalCode() : 0)
                .city(entity.getAddress() != null ? entity.getAddress().getCity() : "")
                .created(created)
                .build();
    }
}

