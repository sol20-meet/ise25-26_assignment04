# Manual Test Plan for OSM Import Feature

## Prerequisites
- Application running on `http://localhost:8080`
- Docker PostgreSQL container running
- `jq` installed (optional, for JSON formatting)

## Test Steps

### Step 1: Start Application
```bash
# Start PostgreSQL container (if not already running)
docker run -d -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 postgres:17-alpine

# Start the application
cd application
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**Expected:** Application starts successfully on port 8080

---

### Step 2: Import a Valid Café Node → 201 Created
```bash
curl -X POST http://localhost:8080/api/osm/import/node/5589879349 | jq
```

**Expected Result:**
- HTTP Status: `201 Created`
- Response body contains:
  - `id`: positive number
  - `name`: "RADA Coffee & Rösterei" (or similar)
  - `type`: "CAFE"
  - `created`: `true`
  - Address fields populated
- `Location` header present with `/api/pos/{id}`

**Verify:** Check database to confirm POS was created with correct data

---

### Step 3: Import Again → 200 OK and Same ID
```bash
curl -X POST http://localhost:8080/api/osm/import/node/5589879349 | jq
```

**Expected Result:**
- HTTP Status: `200 OK`
- Response body contains:
  - `id`: **same ID as Step 2**
  - `created`: `false`
  - Same name and address as Step 2
- `Location` header present

**Verify:** Check database - no duplicate POS created, existing one updated

---

### Step 4: Try a Node with amenity=restaurant → 422 Unprocessable Entity

**Note:** You'll need to find a real OSM node ID with `amenity=restaurant`, or use a test node ID that you know has restaurant amenity.

```bash
# Example (replace with actual restaurant node ID if available)
curl -X POST http://localhost:8080/api/osm/import/node/1234567890 | jq
```

**Expected Result:**
- HTTP Status: `422 Unprocessable Entity`
- Response body contains:
  - `statusCode`: 422
  - `errorCode`: "UnsupportedOperationException"
  - `message`: "Unsupported amenity: restaurant"

**Alternative:** If no real restaurant node is available, you can test this via unit tests or by temporarily modifying the OSM client to return mock XML.

---

### Step 5: Try an Invalid Node ID → 400 Bad Request
```bash
# Test with negative node ID
curl -X POST http://localhost:8080/api/osm/import/node/-1 | jq

# Test with non-numeric node ID (Spring will handle this)
curl -X POST http://localhost:8080/api/osm/import/node/abc | jq
```

**Expected Result:**
- HTTP Status: `400 Bad Request`
- Response body contains:
  - `statusCode`: 400
  - `errorCode`: "InvalidNodeIdException" or "MethodArgumentTypeMismatchException"
  - `message`: Contains "Invalid node ID" or "Invalid node ID format"

---

### Step 6: Simulate Network Error (Mock) → 502 Bad Gateway

**Note:** To test network errors, you can:
1. Stop the application temporarily
2. Use a firewall to block OSM API access
3. Modify `OsmClient` temporarily to throw `ExternalServiceException`
4. Use a test that mocks the WebClient

**For manual testing with network interruption:**
```bash
# While application is running, temporarily block OSM API access
# Then run:
curl -X POST http://localhost:8080/api/osm/import/node/5589879349 | jq
```

**Expected Result:**
- HTTP Status: `502 Bad Gateway`
- Response body contains:
  - `statusCode`: 502
  - `errorCode`: "ExternalServiceException"
  - `message`: Contains "Network error" or "OSM API error"

**Alternative:** Test via unit tests that mock `OsmClient` to throw `ExternalServiceException`.

---

## Additional Verification Tests

### Test Non-Existent Node → 404 Not Found
```bash
curl -X POST http://localhost:8080/api/osm/import/node/999999999999 | jq
```

**Expected:** HTTP 404 with `OsmNodeNotFoundException`

### Test Missing Required Fields → 400 Bad Request
```bash
# This would require an OSM node with missing name/address fields
# Usually tested via unit tests with fixture data
```

---

## Summary of Expected HTTP Status Codes

| Scenario | HTTP Status | Error Code |
|----------|-------------|------------|
| Valid café node (new) | 201 Created | - |
| Valid café node (update) | 200 OK | - |
| Non-cafe amenity | 422 Unprocessable Entity | UnsupportedOperationException |
| Invalid node ID | 400 Bad Request | InvalidNodeIdException |
| Non-numeric node ID | 400 Bad Request | MethodArgumentTypeMismatchException |
| Network/parse error | 502 Bad Gateway | ExternalServiceException |
| Node not found | 404 Not Found | OsmNodeNotFoundException |

