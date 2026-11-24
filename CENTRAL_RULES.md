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
- Use `java.time.Instant` for timestamps (e.g. `createdAt`, `lastUpdated`, `eventDate`). Do not use `LocalDateTime` for
  them.
- In Thymeleaf, format an `Instant` with an explicit zone: `#temporals.format(value, 'dd MMM yyyy HH:mm', 'UTC')`.
- Ideally, show timestamps in the time zone of the client's browser, not a fixed zone. Render the `Instant` as an ISO
  string (e.g. `<time th:datetime="${value}">`) and let the browser format it (`Intl.DateTimeFormat` /
  `toLocaleString`). Keep the explicit-zone `#temporals.format(..., 'UTC')` text inside the tag as a fallback for when
  JavaScript is off.

### Optional numeric values (e.g. salary)
- Use wrapper types (`Integer`, `Long`) and `null` to mean "not provided". Do not use `0` as a marker.
- Keep the HTML `min` attribute consistent with the validation (`min="1"` for `@Positive`).

### Variable Naming
- State and Value Transitions: Always use `current` and `previous` prefixes when dealing with changing values, state
  transitions, or event history.
- Do not name parameters with a single letter (e.g. `q`, `s`, `n`).

### Code style
- Use method references (`Type::method`) instead of lambdas that only call one method
  (`item -> item.method()`).
- Keep code simple: plain loops and explicit code over generic helpers and clever abstractions.

### Database Queries (avoid N+1)
- Never call a repository method inside a loop (`for`, `forEach`, `stream().map(...)`). Fetch all the data with one
  query before the loop.
- Counting or aggregating per group (e.g. per status) must be done with a single `GROUP BY` query. Do not call
  `countByX(...)` once per value.
- Before finishing a task that touches repositories or services, check that the number of queries does not grow with
  the number of rows or enum values.
- Write `@Query` strings as Java text blocks (`"""`), one clause per line (`SELECT`, `FROM`, `WHERE`, `GROUP BY`, ...).
  Do not build queries with `+` string concatenation.

### Reading data for views
- For simple reads that only load records with their linked entities, without conditions (no filtering, grouping
  or calculations), use `@EntityGraph(attributePaths = ...)` on a built-in or derived repository method
  (e.g. `findAll(Sort)`). In all other cases write the query with `@Query`.
- Repositories return entities; the service maps them to DTOs (e.g. in a private static mapping method), so
  controllers and templates never get entities.

### Query formatting
- Write all query keywords in UPPERCASE: `SELECT`, `FROM`, `JOIN`, `WHERE`, `AND`, `OR`, `IN`, `IS NULL`, `BETWEEN`,
  `GROUP BY`, `HAVING`, `ORDER BY`, ...
- Put every clause on its own line. All clauses have the same indentation inside the text block.
- A continuation of a clause (`JOIN` after `FROM`, extra `AND` / `OR` conditions after `WHERE`) is indented one level
  (4 spaces) deeper than its clause.
- Aliases are meaningful full words, never single letters or abbreviations. By default, an alias is the entity name in
  lowerCamelCase; when the same entity is used twice in one query, the alias says the role (e.g. `currentGroup`,
  `nextGroup`).


### Import / Export formats (JSON)
- Every new JSON format (a file that is imported or exported) must have a Swagger (OpenAPI, `springdoc`) schema.
- Build the schema from the DTO: Jakarta Validation annotations (`@NotBlank`, `@Size`, `@Positive`, ...) for the rules,
  `@Schema` only for descriptions and examples. Do not describe the format in a Javadoc comment that has to be kept in
  sync by hand.
- If the file is not the request body of an endpoint, add its DTO to the OpenAPI document
  in `OpenApiConfig` and include the endpoint paths in its `GroupedOpenApi`.

## Architecture
- Follow the standard Spring Boot layered package structure:
  - `com.university_cms.model` (JPA entities)
  - `com.university_cms.model.enums` (enums used by the entities)
  - `com.university_cms.repository` (Spring Data interfaces)
  - `com.university_cms.service` (business logic, transaction management)
  - `com.university_cms.controller` (Spring MVC controllers)
  - `com.university_cms.dto` (form backing objects / DTOs)
  - `com.university_cms.config` (Spring configuration)

## Dependencies & pom.xml Management
- All build dependencies must strictly be configured in `pom.xml`.
- Required Spring Boot starters:
  - `spring-boot-starter-data-jpa` (uses Jakarta Persistence `jakarta.persistence.*`)
  - `spring-boot-starter-webmvc` (Spring MVC; called `spring-boot-starter-web` before Spring Boot 4)
  - `spring-boot-starter-flyway` (in Spring Boot 4 Flyway needs its own starter, `flyway-core` alone is not enough)
  - `org.flywaydb:flyway-database-postgresql`
  - `spring-boot-starter-thymeleaf`
  - `spring-boot-starter-validation`
  - `org.postgresql:postgresql`
- Whenever adding new entities or features that require third-party or Spring libraries, the agent MUST first verify
  that the appropriate dependency exists in `pom.xml`, and add it if missing.
- After updating `pom.xml`, remind the user to trigger Maven project sync.
- Do NOT hardcode `<version>` tags for official Spring Boot starters and managed dependencies in `pom.xml` (rely on
  Spring Boot parent version management).
- Exception: `org.springdoc:springdoc-openapi-starter-webmvc-ui` is not managed by Spring Boot, so its `<version>` is
  set explicitly. Use a version that supports Spring Boot 4 (springdoc 3.x; 2.x is for Spring Boot 3).
- Do not add random dependencies from external repositories unless strictly necessary.
- Before adding or using any Spring Boot annotations/features, verify them using the **Context7 MCP server** to ensure
  compatibility with Spring Boot 4.x and Jakarta EE 11 (`jakarta.persistence.*`, `jakarta.validation.*`).

## Tooling & MCP
- Use **Context7 MCP** to query official and up-to-date Spring Boot and Thymeleaf documentation whenever unsure about
  syntax, deprecations, or configuration

## Testing
- Unit tests: JUnit 5 + Mockito
- Do not use @SpringBootTest for simple unit tests
- Name every test method `<method>_should<Result>_when<Condition>`

### Test data
- Describe the test data once, as fields at the top of the test class, where the object is created and its values
  are written. Do not create test objects inside test methods or setup methods, and do not add a separate constant
  for a single value of such an object.
- Immutable objects (records, value objects) may be `private static final`. Objects that a test can change are plain
  `private final` instance fields: the test framework creates a new instance of the test class for every test (for
  example, the JUnit 5 default), so every test gets new objects.
- A setup method (`@BeforeEach`) only does what a field initializer cannot: saving objects to a database or another
  store, setting generated values, reading data from outside the test.
- Everywhere else read the values from these objects with getters or record accessors (`item.getName()`,
  `row.name()`): in other test objects, expected values, paths, messages and values built from other values. Never
  type the same literal twice.
- Build the expected result of a calculation by hand in the test, not with the code under test, so the test does not
  check the code with the same code.
- Comments say what the data is for, not which values it has.
- Texts that the user sees and values inside annotations stay as literals.

## Do NOT
- Do not add changes in this file without asking
- Do not add dependencies without asking
- Never run git commands that change the repository: `git commit`, `git push`, `git add`, `git reset`, `git merge`,
  `git rebase`, `git checkout -b`, creating or merging merge requests. The user does all of this themselves. Only edit
  files and run tests; leave the changes uncommitted so they show up in the IDE. Reading git state (`git status`,
  `git diff`, `git log`) is allowed
- Do not change docker-compose.yml unless the task says so
- Do not change .gitlab-ci.yml
- Do not change application.yaml
- Do not rewrite existing working code without explaining why
- Do not change, rename or delete an existing Flyway migration (`src/main/resources/db/migration`) without asking
  first, not even whitespace. Flyway keeps a checksum of every applied migration, so any change makes the application
  fail to start on a database where the migration was already applied. Put the change into a new migration instead
