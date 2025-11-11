# OSM Import Agents

## Parser Agent (OsmParser)

**Input:** OSM XML string, node ID  
**Output:** `ParsedOsmNode` (lat, lon, tags map)

**Responsibilities:** Parse OSM 0.6 XML, extract coordinates and tags, validate structure.

**Invariants:** XXE protection enabled; non-null tags map; throws `OsmNodeNotFoundException` if node missing; throws `ExternalServiceException` on parse failures.

---

## Mapper Agent (OsmMapper)

**Input:** Parsed node (lat, lon, tags)  
**Output:** `PosEntity` with populated fields

**Responsibilities:** Map OSM tags to POS fields; validate amenity="cafe"; extract required fields (name, address); parse house number with suffix.

**Rules:** `amenity=cafe` → `PosType.CAFE` (required); `name` required; `addr:*` fields required; `description` falls back to `name`; campus defaults to `ALTSTADT`.

---

## Import Agent (OsmImportService)

**Input:** OSM node ID  
**Output:** `OsmImportPosDto` with `created` flag

**Orchestration:** Validate ID → fetch XML → parse → check amenity → map to entity → idempotent lookup → update/create → return DTO.

**Idempotency:** Repository query `findFirstByNameAndStreetAndHouseNumberAndCity()` ensures same address = same POS.

**Error Mapping:** Invalid ID → 400; non-cafe amenity → 422; network/parse errors → 502; node not found → 404.
