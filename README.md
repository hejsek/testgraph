# Country Routing Service

A small Java 21 and Spring Boot backend application for finding a land route
between countries identified by their three-letter `cca3` codes.

The application loads the country graph once at startup and uses breadth-first
search (BFS) to return a shortest land route.

## Requirements

- Java 21
- Maven 3.6.3 or newer

## Build and Test

```bash
mvn clean package
```

Run only the tests with:

```bash
mvn test
```

## Run

```bash
mvn spring-boot:run
```

By default, country data is loaded from:

```text
https://raw.githubusercontent.com/mledoze/countries/master/countries.json
```

The URL is configured with the `countries.url` property in
`src/main/resources/application.properties`. It can be overridden at startup:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--countries.url=https://example.com/countries.json"
```

Country source connection and response timeouts are configured with:

```properties
countries.connect-timeout=3s
countries.read-timeout=10s
```

The application fails during startup if the country data cannot be downloaded
or deserialized, if the source returns no countries, or if the dataset contains:

- null country records
- missing, blank, lowercase, or otherwise malformed `cca3` codes
- duplicate country codes
- malformed border codes
- self-referencing borders
- border references to countries that are not present in the dataset

Repeated border codes for the same country are normalized to one graph edge.

## NOTES

1. The routing graph is undirected. A land crossing is included only when both
countries list each other in their downloaded `borders` data. Asymmetric source
entries are ignored and logged during startup. For example, Sri Lanka (`LKA`)
lists India (`IND`) while India does not list Sri Lanka, so that pair does not
become a routing edge.
 
2. Country data is validated before the immutable graph is published. Invalid
data prevents application startup so routing requests cannot use an incomplete
or silently overwritten graph.

## API

### Find a route

```http
GET /routing/{origin}/{destination}
```

Example request:

```bash
curl http://localhost:8080/routing/CZE/ITA
```

Example response:

```json
{
  "route": ["CZE", "AUT", "ITA"]
}
```

Country codes are case-insensitive and normalized to uppercase. A request with
the same valid origin and destination already works:

```bash
curl http://localhost:8080/routing/cze/CZE
```

```json
{
  "route": ["CZE"]
}
```

Invalid countries return HTTP 400:

```json
{
  "message": "Unknown country code: XXX"
}
```

Countries with no connecting land route return HTTP 400:

```json
{
  "message": "No land route found between CZE and ISL"
}
```

## Design Decisions

- **Spring Boot 4.0.6:** This is the current stable generation and is suitable
  for a new Java 21 project without legacy dependency constraints. Spring Boot
  3.5 would be a safer choice for an existing application whose dependencies
  have not yet adopted Spring Framework 7, Jakarta EE 11, or Jackson 3.
- **Maven starters:** The web starter supplies the MVC runtime and Jackson.
  The standard test starter supplies JUnit, AssertJ, and Mockito. Boot 4
  modularizes test support, so the focused web MVC test starter supplies
  MockMvc auto-configuration.
- **Records for DTOs:** The request uses small data-only models. Records make
  their immutability and JSON shape explicit without generated getters,
  setters, or boilerplate. Mutable classes would be useful only if the values
  needed staged mutation.
- **Constructor injection:** Required dependencies are visible in constructors,
  cannot be forgotten after construction, and can be supplied directly in
  unit tests. Field injection hides dependencies and makes isolated testing
  harder.
- **Configurable URL:** Keeping the URL outside Java code allows environment
  overrides and tests without recompilation.
- **Load once at startup:** Route requests read a local map instead of
  downloading the full dataset on every request. This gives predictable request
  latency. A refresh mechanism is unnecessary for this assignment.
- **Immutable graph:** `Map.copyOf` and `List.copyOf` prevent accidental shared
  mutation. A mutable concurrent structure would only be justified if runtime
  refreshes were required.
- **Reciprocal borders:** Physical land crossings are modeled as undirected
  edges, but only when both countries report the relationship. This avoids
  inventing a crossing from a single questionable source entry.
- **`Locale.ROOT`:** Country codes are machine identifiers. Locale-independent
  uppercasing avoids language-specific casing behavior.
- **Thin controller:** HTTP mapping stays in the controller while validation and
  routing rules stay in the service. This keeps business behavior reusable and
  independently testable.
- **Global exception handler:** Centralized translation produces one stable
  error shape and avoids repeated controller `try/catch` blocks.
