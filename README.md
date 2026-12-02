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

The data is added only to an empty database. All sample users have the email `first.last@university.example` and
the password `Password1`; after the data is created, the log shows one user of every role to log in with.

The lessons are repeated every week, from two weeks before the current week to four weeks after it, so the view of a
month has lessons; the lessons of the current week that the file marks as cancelled are cancelled only in that week.
A database that already has data is not changed, so to get the lessons of several weeks start with an empty database
(see below).

### Test users

Log in at <http://localhost:8080/login>. On the login page the drop-down button next to the Email field lists all
users, so you do not have to type the email.

| Role    | Email                                  | Password    | What the user can open                                               |
|---------|----------------------------------------|-------------|----------------------------------------------------------------------|
| OWNER   | `owner@university.example`             | `Password1` | everything, like ADMIN; the account cannot be changed or deactivated |
| ADMIN   | `olha.romanenko@university.example`    | `Password1` | everything, including the admin panel `/admin/users`                 |
| STAFF   | `oleh.didenko@university.example`      | `Password1` | reference data, groups, teachers, students, lessons                  |
| TEACHER | `ivan.petrenko@university.example`     | `Password1` | My schedule (`/my-schedule`, cancels and restores own lessons) and My courses (`/my-courses`) |
| STUDENT | `olena.shevchenko@university.example`  | `Password1` | My schedule (`/my-schedule`), the schedule of their group            |

The users of the roles ADMIN, STAFF, TEACHER and STUDENT are created by the sample data. Without the profile
`create-sample-data` there are no users except the OWNER.

- A migration runs only once, so the OWNER is created with the values that were set at the first start of a database.
  Changing the variables later does not change the existing OWNER; for a new OWNER start with an empty database (see
  the commands below).
- The password and the email must not contain a single quote `'`. The password is saved only as a BCrypt hash.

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
