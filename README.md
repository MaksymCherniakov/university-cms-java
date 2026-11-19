# University Schedule App

A web application for managing the lesson schedule of a university.
Students and teachers see their schedule for a day or a month, and dean's office employees make the schedule
with automatic conflict checks (teacher, room, group).

Java 25, Spring Boot 4, Thymeleaf, PostgreSQL, Flyway, Bootstrap 5, Maven.

## How to run

```bash
docker compose up -d
./mvnw spring-boot:run
```

Open <http://localhost:8080/>.

### With sample data

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=create-sample-data
```

In PowerShell put the argument in quotes:

```powershell
./mvnw spring-boot:run "-Dspring-boot.run.profiles=create-sample-data"
```

The data is added only to an empty database. Sample users: `first.last@university.example`, password `Password1`.
There is one ADMIN and one STAFF user; after the data is created, the log shows one user of every role to log in with.

To start again with an empty database:

```bash
docker compose down -v
docker compose up -d
```

## Tests

```bash
./mvnw test
```

Some tests use PostgreSQL, so start it first (`docker compose up -d`).

## Documentation

- [SPEC.md](SPEC.md) - product specification.
- [CENTRAL_RULES.md](CENTRAL_RULES.md) - project rules.
