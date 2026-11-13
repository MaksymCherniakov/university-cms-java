# Project Rules

## Stack
- Java 25+
- Spring Boot 4.x
- Spring MVC + Thymeleaf
- Spring Data JPA
- PostgreSQL
- Flyway
- Bootstrap 5
- Docker Compose
- Maven

## Conventions
- Packages: model, repository, service, controller, dto, config
- Controllers must not contain business logic
- Use DTOs for forms and API boundaries 
- Validate input with Jakarta Validation

### Date/Time
- Use `java.time.Instant` for timestamps (e.g. `createdAt`, `lastUpdated`, `eventDate`). Do not use `LocalDateTime` for them.
- In Thymeleaf, format an `Instant` with an explicit zone: `#temporals.format(value, 'dd MMM yyyy HH:mm', 'UTC')`.
- Ideally, show timestamps in the time zone of the client's browser, not a fixed zone. Render the `Instant` as an ISO string (e.g. `<time th:datetime="${value}">`) and let the browser format it (`Intl.DateTimeFormat` / `toLocaleString`). Keep the explicit-zone `#temporals.format(..., 'UTC')` text inside the tag as a fallback for when JavaScript is off.

### Optional numeric values (e.g. salary)
- Use wrapper types (`Integer`, `Long`) and `null` to mean "not provided". Do not use `0` as a marker.
- Keep the HTML `min` attribute consistent with the validation (`min="1"` for `@Positive`).

- ### Variable Naming
- State and Value Transitions: Always use `current` and `previous` prefixes when dealing with changing values, state transitions, or event history.
- Do not name parameters with a single letter (e.g. `q`, `s`, `n`).

### Database Queries (avoid N+1)
- Never call a repository method inside a loop (`for`, `forEach`, `stream().map(...)`). Fetch all the data with one query before the loop.
- Counting or aggregating per group (e.g. per status) must be done with a single `GROUP BY` query. Do not call `countByX(...)` once per value.
- Before finishing a task that touches repositories or services, check that the number of queries does not grow with the number of rows or enum values.
- Write `@Query` strings as Java text blocks (`"""`), one clause per line (`select`, `from`, `where`, `group by`, ...). Do not build queries with `+` string concatenation.

### Import / Export formats (JSON)
- Every new JSON format (a file that is imported or exported) must have a Swagger (OpenAPI, `springdoc`) schema.
- Build the schema from the DTO: Jakarta Validation annotations (`@NotBlank`, `@Size`, `@Positive`, ...) for the rules, `@Schema` only for descriptions and examples. Do not describe the format in a Javadoc comment that has to be kept in sync by hand.
- If the file is not the request body of an endpoint (for example an uploaded file), add its DTO to the OpenAPI document in `OpenApiConfig` and include the endpoint paths in its `GroupedOpenApi`.

## Architecture
- Follow standard Spring Boot layered package structure:
  - `com.example.jobtracker.model` (JPA entities, Enums)
  - `com.example.jobtracker.repository` (Spring Data interfaces)
  - `com.example.jobtracker.service` (business logic, transaction management)
  - `com.example.jobtracker.controller` (Spring MVC controllers)
  - `com.example.jobtracker.dto` (form backing objects / DTOs)

## Dependencies & pom.xml Management
- All build dependencies must strictly be configured in `pom.xml`.
- Required Spring Boot starters:
  - `spring-boot-starter-data-jpa` (uses Jakarta Persistence `jakarta.persistence.*`)
  - `spring-boot-starter-web` (Spring MVC)
  - `spring-boot-starter-thymeleaf`
  - `spring-boot-starter-validation`
  - `org.postgresql:postgresql`
- Whenever adding new entities or features that require third-party or Spring libraries, the agent MUST first verify that the appropriate dependency exists in `pom.xml`, and add it if missing.
- After updating `pom.xml`, remind the user to trigger Maven project sync.
- Do NOT hardcode `<version>` tags for official Spring Boot starters and managed dependencies in `pom.xml` (rely on Spring Boot parent version management).
- Exception: `org.springdoc:springdoc-openapi-starter-webmvc-ui` is not managed by Spring Boot, so its `<version>` is set explicitly (2.6.0 matches Spring Boot 3.3.x).
- Do not add random dependencies from external repositories unless strictly necessary.
- Before adding or using any Spring Boot annotations/features, verify them using the **Context7 MCP server** to ensure compatibility with Spring Boot 3.3.x and Jakarta EE 10 (`jakarta.persistence.*`, `jakarta.validation.*`).

## Tooling & MCP
- Use **Context7 MCP** to query official and up-to-date Spring Boot and Thymeleaf documentation whenever unsure about syntax, deprecations, or configuration

## Testing
- Unit tests: JUnit 5 + Mockito
- Do not use @SpringBootTest for simple unit tests

## Do NOT
- Do not add dependencies without asking
- Do not change docker-compose.yml unless the task says so
- Do not change .gitlab-ci.yml
- Do not change application.yaml
- Do not rewrite existing working code without explaining why