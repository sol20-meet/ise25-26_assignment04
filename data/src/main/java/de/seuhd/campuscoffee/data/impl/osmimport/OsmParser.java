package de.seuhd.campuscoffee.data.impl.osmimport;

import de.seuhd.campuscoffee.domain.exceptions.ExternalServiceException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Parser for OpenStreetMap XML node data.
 * <p>
 * This parser extracts latitude, longitude, and tags from OSM XML format.
 * It provides safe XML parsing with protection against XXE (XML External Entity) attacks.
 * <p>
 * The parser expects XML in the OSM 0.6 API format:
 * <pre>{@code
 * <osm version="0.6">
 *   <node id="..." lat="..." lon="...">
 *     <tag k="key" v="value"/>
 *   </node>
 * </osm>
 * }</pre>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OsmParser {

    /**
     * Parses OSM node XML and extracts node data.
     * <p>
     * This method parses the XML content, validates the structure, and extracts:
     * <ul>
     *   <li>Latitude and longitude coordinates</li>
     *   <li>All tag key-value pairs</li>
     * </ul>
     *
     * @param xmlContent the XML content as a string; must not be null
     * @param nodeId the expected node ID for validation; must not be null
     * @return parsed node data containing lat, lon, and tags; never null
     * @throws OsmNodeNotFoundException if the XML doesn't contain a valid OSM node element
     * @throws ExternalServiceException if XML parsing fails due to malformed XML or other parsing errors
     */
    @NonNull
    public ParsedOsmNode parseNodeXml(@NonNull String xmlContent, @NonNull Long nodeId) 
            throws OsmNodeNotFoundException, ExternalServiceException {
        log.debug("Parsing OSM XML for node {}", nodeId);
        
        try {
            Document doc = parseXmlDocument(xmlContent);
            Element nodeElement = extractNodeElement(doc, nodeId);
            
            Double lat = parseDoubleAttribute(nodeElement, "lat");
            Double lon = parseDoubleAttribute(nodeElement, "lon");
            Map<String, String> tags = parseTags(nodeElement);
            
            return new ParsedOsmNode(nodeId, lat, lon, tags);
        } catch (OsmNodeNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Parse error for node {}: {}", nodeId, e.getMessage());
            throw new ExternalServiceException("Failed to parse OSM XML", e);
        }
    }

    /**
     * Parses XML string into a Document with XXE protection enabled.
     *
     * @param xmlContent the XML content to parse
     * @return the parsed Document
     * @throws ExternalServiceException if parsing fails
     */
    @NonNull
    private Document parseXmlDocument(@NonNull String xmlContent) throws ExternalServiceException {
        try {
            DocumentBuilderFactory factory = createSecureDocumentBuilderFactory();
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new ExternalServiceException("Failed to parse XML document", e);
        }
    }

    /**
     * Creates a DocumentBuilderFactory with XXE protection features enabled.
     *
     * @return a configured DocumentBuilderFactory
     */
    @NonNull
    private DocumentBuilderFactory createSecureDocumentBuilderFactory() {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            // Disable external entity resolution to prevent XXE attacks
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setExpandEntityReferences(false);
        } catch (Exception e) {
            log.warn("Failed to set some XML security features: {}", e.getMessage());
        }
        return factory;
    }

    /**
     * Extracts and validates the node element from the OSM document.
     *
     * @param doc the parsed XML document
     * @param expectedNodeId the expected node ID
     * @return the node element
     * @throws OsmNodeNotFoundException if no valid node is found
     */
    @NonNull
    private Element extractNodeElement(@NonNull Document doc, @NonNull Long expectedNodeId) 
            throws OsmNodeNotFoundException {
        Element root = doc.getDocumentElement();
        if (!"osm".equals(root.getNodeName())) {
            throw new OsmNodeNotFoundException(expectedNodeId);
        }
        
        NodeList nodeList = root.getElementsByTagName("node");
        if (nodeList.getLength() == 0) {
            throw new OsmNodeNotFoundException(expectedNodeId);
        }
        
        Element nodeElement = (Element) nodeList.item(0);
        validateNodeId(nodeElement, expectedNodeId);
        
        return nodeElement;
    }

    /**
     * Validates that the node element's ID matches the expected value.
     *
     * @param nodeElement the node element to validate
     * @param expectedNodeId the expected node ID
     */
    private void validateNodeId(@NonNull Element nodeElement, @NonNull Long expectedNodeId) {
        String idAttr = nodeElement.getAttribute("id");
        if (!String.valueOf(expectedNodeId).equals(idAttr)) {
            log.warn("Node ID mismatch: expected {}, got {}", expectedNodeId, idAttr);
        }
    }

    /**
     * Parses a double attribute from an XML element.
     * Returns null if the attribute is missing or invalid.
     *
     * @param element the XML element
     * @param attributeName the name of the attribute to parse
     * @return the parsed double value, or null if missing/invalid
     */
    @Nullable
    private Double parseDoubleAttribute(@NonNull Element element, @NonNull String attributeName) {
        String value = element.getAttribute(attributeName);
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            log.warn("Invalid {} value: {}", attributeName, value);
            return null;
        }
    }

    /**
     * Parses all tag elements from a node element into a map.
     * Only includes tags with non-empty keys and non-null values.
     *
     * @param nodeElement the node element containing tags
     * @return a map of tag keys to values; never null, may be empty
     */
    @NonNull
    private Map<String, String> parseTags(@NonNull Element nodeElement) {
        Map<String, String> tags = new HashMap<>();
        NodeList tagList = nodeElement.getElementsByTagName("tag");
        
        for (int i = 0; i < tagList.getLength(); i++) {
            Node tagNode = tagList.item(i);
            if (tagNode.getNodeType() == Node.ELEMENT_NODE) {
                parseTagElement((Element) tagNode, tags);
            }
        }
        
        return tags;
    }

    /**
     * Parses a single tag element and adds it to the tags map if valid.
     *
     * @param tagElement the tag element to parse
     * @param tags the map to add the tag to
     */
    private void parseTagElement(@NonNull Element tagElement, @NonNull Map<String, String> tags) {
        String key = tagElement.getAttribute("k");
        String value = tagElement.getAttribute("v");
        if (key != null && !key.isEmpty() && value != null) {
            tags.put(key, value);
        }
    }

    /**
     * Internal data structure for parsed OSM node data.
     */
    public record ParsedOsmNode(
            @NonNull Long nodeId,
            @Nullable Double lat,
            @Nullable Double lon,
            @NonNull Map<String, String> tags
    ) {}
}
