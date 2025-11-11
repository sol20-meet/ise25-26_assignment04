package de.seuhd.campuscoffee.data.impl.osmimport;

import de.seuhd.campuscoffee.domain.exceptions.ExternalServiceException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

/**
 * Client for fetching OpenStreetMap node data via HTTP.
 * Uses Spring WebClient to fetch XML from the OSM API.
 */
@Component
@Slf4j
public class OsmClient {
    private static final String OSM_API_BASE_URL = "https://www.openstreetmap.org/api/0.6/node/";
    
    private final WebClient webClient;

    public OsmClient() {
        this.webClient = WebClient.builder()
                .baseUrl(OSM_API_BASE_URL)
                .build();
    }

    /**
     * Fetches the XML content for an OSM node by its ID.
     *
     * @param nodeId the OSM node ID
     * @return the XML content as a string
     * @throws OsmNodeNotFoundException if the node doesn't exist (404)
     * @throws ExternalServiceException if network or server errors occur
     */
    @NonNull
    public String fetchNodeXml(@NonNull Long nodeId) throws OsmNodeNotFoundException, ExternalServiceException {
        log.debug("Fetching OSM node {} from API", nodeId);
        
        try {
            return webClient.get()
                    .uri("/{id}", nodeId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, this::handleClientError)
                    .onStatus(HttpStatusCode::is5xxServerError, this::handleServerError)
                    .bodyToMono(String.class)
                    .block();
        } catch (WebClientResponseException e) {
            if (e.getStatusCode().is4xxClientError()) {
                log.warn("OSM node {} not found: {}", nodeId, e.getMessage());
                throw new OsmNodeNotFoundException(nodeId);
            }
            log.error("OSM API error for node {}: {}", nodeId, e.getMessage());
            throw new ExternalServiceException("OSM API error", e);
        } catch (WebClientException e) {
            log.error("Network error fetching OSM node {}: {}", nodeId, e.getMessage());
            throw new ExternalServiceException("Network error", e);
        } catch (Exception e) {
            log.error("Unexpected error fetching OSM node {}: {}", nodeId, e.getMessage());
            throw new ExternalServiceException("Failed to fetch OSM node", e);
        }
    }

    private Mono<? extends Throwable> handleClientError(ClientResponse response) {
        return response.bodyToMono(String.class)
                .flatMap(body -> {
                    log.warn("Client error from OSM API");
                    return Mono.error(new OsmNodeNotFoundException(extractNodeIdFromResponse(response)));
                });
    }

    private Mono<? extends Throwable> handleServerError(ClientResponse response) {
        return response.bodyToMono(String.class)
                .flatMap(body -> {
                    log.error("Server error from OSM API");
                    return Mono.error(new ExternalServiceException("OSM API server error"));
                });
    }

    private Long extractNodeIdFromResponse(ClientResponse response) {
        // Try to extract node ID from URI if possible
        String path = response.request().getURI().getPath();
        try {
            String[] parts = path.split("/");
            return Long.parseLong(parts[parts.length - 1]);
        } catch (Exception e) {
            return 0L; // Fallback
        }
    }
}

