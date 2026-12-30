# University Schedule App

A web application for managing the lesson schedule of a university.
Students and teachers see their schedule for a day or a month, and dean's office employees make the schedule
with automatic conflict checks (teacher, room, group). Six roles (anonymous, student, teacher, staff, admin, owner)
see and do only what their role allows.

Java 25, Spring Boot 4, Spring Security, Thymeleaf, PostgreSQL, Flyway, Bootstrap 5, Maven, Docker Compose.

## Live demo

The application runs on one AWS EC2 server in Stockholm (Docker Compose: the app, PostgreSQL and Caddy; the steps are
in [deploy/README.md](deploy/README.md)): <http://56.228.168.5/>. It is plain HTTP, there is no domain yet.

The server works on a schedule: two Amazon EventBridge Scheduler schedules start it at 08:00 and stop it at 19:00
(Europe/Warsaw time) from Monday to Friday. At other times the link does not open. After the start the site
is available in 1-2 minutes. The database has the sample data.

## Screenshots

| | |
|---|---|
| ![Public courses](docs/public-courses.png) | ![Login](docs/login.png) |
| **Courses** are the only data that an anonymous user sees. | **Login** with a list of the sample users for development. |
| ![Student schedule, month](docs/my-schedule-student-month.png) | ![Teacher schedule](docs/my-schedule-teacher.png) |
| **A student** sees the schedule of their group for a day or a month. | **A teacher** sees their own lessons and cancels or restores them. |
| ![Lessons of the dean's office](docs/lessons-staff.png) | ![Conflict check](docs/lesson-conflict.png) |
| **Staff** make the schedule: create, edit, cancel and restore lessons. | **Conflict check**: the teacher, the room and the group cannot be in two lessons at the same pair. |
| ![Admin panel](docs/admin-users.png) | ![Page not found](docs/not-found.png) |
| **Admin panel**: create STAFF and ADMIN, edit data, deactivate, reset a password, add and remove roles. | **Error pages** (403, 404, 500) are in the same layout and do not show technical details. |

## What the application does

| Role      | What the user can do                                                                                            |
|-----------|-----------------------------------------------------------------------------------------------------------------|
| Anonymous | Sees the public list of courses, registers as a student, logs in.                                               |
| Student   | Sees the schedule of their group (day or month), the lists of subjects, groups and teachers.                    |
| Teacher   | Sees their own schedule and their courses, cancels and restores only their own lessons.                         |
| Staff     | Manages reference data (faculties, departments, subjects, rooms, pairs), groups and lessons, creates students and teachers.|
| Admin     | Everything of Staff, and also deletes records, edits any user, deactivates and activates users, resets passwords, adds and removes roles, edits past lessons. |
| Owner     | Everything of Admin. The account is created by a migration and cannot be changed or deactivated by anybody.     |

Main rules of the schedule:

- **Conflicts.** A lesson is not saved when the teacher, the room or one of its groups already has a lesson at the same
  date and pair; the form shows every conflict. Cancelled lessons do not block a pair; restoring a lesson checks the
  conflicts again.
- **Past lessons.** Only Admin and Owner change, cancel or restore a lesson of a past day.
- **Accounts.** A student registers on their own. Accounts that other people create get a one-time password, and the
  user must set their own password at the first login (password rules: 8-72 characters, a letter and a digit).
  Changing a password ends the other sessions of the user; deactivating a user or resetting a password ends all of them.
- **Deactivation.** A deactivated user cannot log in, and their lessons stay in the history. A teacher with lessons
  from today on cannot be deactivated until the lessons are given to another teacher.

The full list of roles, rules and user stories is in [SPEC.md](SPEC.md); the features are described one by one in
[features.md](features.md).

## Technical decisions

- **Layers.** `controller -> service -> repository`. Controllers have no business logic, work with DTOs (forms and
  rows) and never return entities; a service maps entities to DTOs.
- **Security in two lines.** URL rules in `SecurityConfig` and `@PreAuthorize` on the service methods (one meta
  annotation per action, for example `@CanCreateStudent`), so a method is protected also when it is called from
  another place. CSRF is on for all POST requests.
- **Validation.** Jakarta Validation in the forms, errors are shown near the field. What only the database can check
  (a unique email, a unique group name) is read from the constraint and shown near the field too.
- **No N+1.** Repositories load the linked records with `@EntityGraph` or one `@Query`; counting by groups is one
  `GROUP BY` query. Queries are written as Java text blocks.
- **Time.** Timestamps are `Instant`. "Today" is the day of the user: the browser sends its time zone in a cookie and the
  server reads it, so the check "is this lesson in the past" is correct for the user.
- **Schema.** Only Flyway migrations change the database (`ddl-auto=validate`); the OWNER and the grid of pairs are
  created by migrations, the OWNER email and password come from the environment variables `OWNER_EMAIL` and
  `OWNER_PASSWORD`.
- **Errors.** One `GlobalExceptionHandler` turns a missing record into 404; the pages 403, 404, 500 and the pages of
  other client errors are in the layout and do not show the exception text.
- **Texts.** All texts of the interface are in `messages.properties`, the templates have no hard-coded text.

## Project structure

```
src/main/java/com/university_cms
  config/        security, filters, sample data runner, converters
  controller/    Spring MVC controllers (schedule, university, user), the menu, the global error handler
  dto/           forms and rows for the pages
  exception/     business exceptions
  model/         JPA entities and enums
  repository/    Spring Data repositories
  service/       business logic (schedule, university, user), sample data
src/main/resources
  db/migration/  Flyway migrations
  templates/     Thymeleaf pages and the layout
  static/        CSS and the JavaScript of the modal windows
docs/            screenshots for this README
```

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

- `owner@university.example` with `Password1` is the OWNER for local development only: these are the defaults of
  `OWNER_EMAIL` and `OWNER_PASSWORD`. On a server the OWNER gets the email and password from the environment
  variables (see [deploy/README.md](deploy/README.md)), so this account does not exist there.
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

## Known limitations

- **No emails.** The one-time password of an account that Staff or Admin creates, or that Admin resets, is generated but
  not delivered to the user (the application does not send emails), so such an account cannot log in until the delivery
  is added. A student who registers on their own is not affected. See section 6 of [SPEC.md](SPEC.md).
- **English only.** The texts are in a message file, so a translation can be added later.
- **Tests do not run a browser.** JavaScript (modal windows, the time zone cookie) is checked by hand, not by the tests.

## Documentation

- [SPEC.md](SPEC.md) - product specification (roles, model, user stories, rules).
- [features.md](features.md) - the features one by one, with the edge cases.
- [CENTRAL_RULES.md](CENTRAL_RULES.md) - project rules.
