# Country Routing Service

A small Java 21 and Spring Boot backend application for finding a land route
between countries identified by their three-letter `cca3` codes.

The application currently loads and validates the country graph, but the route
calculation algorithm is intentionally not implemented.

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

The application fails during startup if the country data cannot be downloaded
or deserialized.

## API

### Find a route

```http
GET /routing/{origin}/{destination}
```

Example request:

```bash
curl http://localhost:8080/routing/CZE/ITA
```

Intended response after route calculation is implemented:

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

Valid, different countries currently also return HTTP 400:

```json
{
  "message": "Route calculation is not implemented yet"
}
```

## Current Limitation

Graph traversal is deliberately left as a TODO in `RoutingService`:

```java
private List<String> calculateRoute(String origin, String destination) {
    // TODO: Implement BFS route calculation later.
    throw new UnsupportedOperationException("Route calculation is not implemented yet");
}
```

The future implementation can add BFS inside this method without changing the
controller or public service API.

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
- **`RestClient`:** Country loading is a single blocking operation during
  startup, so Spring's synchronous client matches the execution model.
  `WebClient` would introduce reactive types without a reactive workflow, while
  `RestTemplate` is the older API. The configured GitHub source labels its JSON
  as `text/plain`, so the client reads text first and then uses Jackson
  explicitly instead of relying on content-type-based converter selection.
- **Configurable URL:** Keeping the URL outside Java code allows environment
  overrides and tests without recompilation.
- **`@PostConstruct`:** The constructor only stores required dependencies.
  Loading remote data in a lifecycle method clearly separates construction
  from initialization and runs after Spring has injected the bean. A constructor
  that performs network I/O is harder to instantiate in tests and can expose a
  partially constructed object in stack traces. `ApplicationRunner` would also
  run after startup setup, but it is application-level machinery for a concern
  owned by one service.
- **Load once at startup:** Route requests read a local map instead of
  downloading the full dataset on every request. This gives predictable request
  latency. A refresh mechanism is unnecessary for this assignment.
- **Immutable graph:** `Map.copyOf` and `List.copyOf` prevent accidental shared
  mutation. A mutable concurrent structure would only be justified if runtime
  refreshes were required.
- **`Locale.ROOT`:** Country codes are machine identifiers. Locale-independent
  uppercasing avoids language-specific casing behavior.
- **Validate before same-country handling:** `XXX/XXX` must not become a valid
  route merely because both path values are equal.
- **Thin controller:** HTTP mapping stays in the controller while validation and
  routing rules stay in the service. This keeps business behavior reusable and
  independently testable.
- **Global exception handler:** Centralized translation produces one stable
  error shape and avoids repeated controller `try/catch` blocks.
- **HTTP 400 for unfinished traversal:** HTTP 501 could be semantically
  defensible, but HTTP 400 is used because it is an explicit assignment
  requirement.
- **No retries, persistence, or cache refresh:** These features do not support
  the requested test scope and would add failure modes without improving the
  hiring exercise.

## Spring Boot 3 and 4

Spring Boot 3 uses Spring Framework 6 and earlier Jakarta EE levels. Spring Boot
4 uses Spring Framework 7, Jakarta EE 11, and Servlet 6.1. Boot 4 defaults to
Jackson 3, improves null-safety metadata with JSpecify, and splits the Boot
codebase into more focused modules.

Both generations support Java 21. Boot 3.5 remains a practical option when
third-party compatibility is the priority. Boot 4 is appropriate here because
the application is new, small, and has no legacy integrations. A real migration
from Boot 3 should first remove deprecated API usage and verify every dependency
against Boot 4.

Official references:

- [Spring Boot system requirements](https://docs.spring.io/spring-boot/system-requirements.html)
- [Spring Boot 4 migration guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)
- [Jackson 3 support in Spring](https://spring.io/blog/2025/10/07/introducing-jackson-3-support-in-spring)
