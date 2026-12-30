# University Schedule App — Product Spec

## 1. Product overview

University Schedule App is a web application for managing the lesson schedule of a university.

Problem. Today the schedule is made by hand (tables, messengers). This causes conflicts: a teacher or a room is booked
for two lessons at the same time, and students do not know the current schedule.

Users:
- OWNER - the owner of the system. There is only one OWNER. The OWNER has the same rights as ADMIN, but cannot be
  deactivated or changed.
- ADMIN - the administrator of the system.
- STAFF - dean's office employees.
- TEACHER - teachers.
- STUDENT - students.

Value:
- STAFF makes the schedule, and the system does not allow conflicting lessons.
- TEACHER sees their own schedule: all lessons they teach, for a chosen day or calendar month, with subject, groups,
  room, pair and time. Cancelled lessons are marked.
- STUDENT sees the schedule of their group for a chosen day or calendar month, with subject, teacher, room, pair and
  time.
- The student's own group is open by default, but the student can also look at the schedule of other groups.
- ADMIN manages user accounts and reference data.

Key features:
- management of reference data: faculties, departments, subjects, rooms, groups;
- management of users and roles;
- creating, editing and cancelling lessons, with conflict checks;
- personal schedule (teacher, student) and schedule of a group or a room;
- self-registration of students;
- public list of courses for anonymous users;
- cancelling and restoring lessons by the teacher.

## 2. Roles

There are five roles: OWNER, ADMIN, STAFF, TEACHER and STUDENT. A user can have several roles at the same time (for
example, TEACHER and STAFF). In this case the rights of all roles are added together.
If a user has the role ADMIN or OWNER, the user gets access to everything, no matter what other roles they have. Roles
are stored in the table `Role`, but this table only has the names of the roles.
The rights of each role are defined in the application code. So a new role does nothing until the code is changed.
A user sees only the pages that are allowed for their roles. A user who is not logged in sees only the public home
page, the registration and login pages and the public list of courses (US-79, US-80).

Who creates accounts:
- a student registers by themselves and gets the role STUDENT;
- STAFF, ADMIN or OWNER can also create a student account with the form "Create student" (US-64);
- STAFF, ADMIN or OWNER creates a teacher account with the form "Create teacher" (US-33).

Anonymous user is a person who is not logged in. It is not a record in the table `Role`, it is just the state "not
logged in":
- sees only the public home page (US-80), the registration and login pages and the public list of courses (US-79);
- can register as a student or log in;
- sees in the list of courses only the code, the name and the department of a subject; does not see any schedule,
  teachers, groups, students or other data;
- is redirected to the login page when opening any other page (US-5).

OWNER is the owner of the system. The OWNER has the same rights as ADMIN, and also:
- there can be only one OWNER in the system;
- can deactivate any user except themselves;
- cannot be deactivated, and nobody changes their roles and data (first name, last name, email); the OWNER changes their
  own password by themselves, like everyone;
- the OWNER account is created only by the initial migration (section 5);
- the role OWNER cannot be created, assigned or removed in the application;
- can edit past lessons;
- can delete reference data records and groups, but only if nothing else refers to them (lessons, students, teachers,
  subjects, etc.); otherwise deleting is not possible.

ADMIN is the administrator of the system and has full rights:
- creates users; together with the OWNER, is the only one who adds and removes roles; deactivates any users except the
  OWNER and themselves, and activates them again;
- changes data of any user: first name, last name, email; and resets the password of a user (the system generates a
  one-time password itself; delivering it to the user is out of scope, section 6), ADMIN does not enter or see the
  password;
- manages reference data, groups and lessons in the same way as STAFF;
- can edit past lessons;
- can delete reference data records and groups, but only if nothing else refers to them (lessons, students, teachers,
  subjects, etc.); otherwise deleting is not possible;
- can delete a student (the profile together with the account, US-68);
- changes the data of a teacher (US-73) and deletes a teacher who has no lessons (US-74).

STAFF is a dean's office employee who makes the schedule:
- sees the schedule of any group, teacher or room;
- creates, changes and cancels lessons (one by one);
- manages reference data (faculties, departments, subjects, rooms, pairs) and groups; adds students to groups and moves
  them;
- sees the list of all students and creates student accounts (US-64, US-66), but does not change the data of a student
  (first name, last name, email) and does not delete students (only ADMIN and OWNER do it, US-50, US-68);
- creates teacher accounts (US-33), but does not change the data of a teacher and does not delete teachers (only ADMIN
  and OWNER do it, US-73, US-74);
- creates and changes reference data and groups, but does not delete them (only ADMIN and OWNER delete, US-53);
- does not edit past lessons.

TEACHER is a teacher:
- sees their own schedule and the schedule of any group, teacher or room;
- sees the list of subjects (read-only: no create, edit or delete);
- sees the list of groups and the page of any group (read-only: no create, edit or delete);
- sees the list of teachers and the page of any teacher with their subjects (read-only, US-70, US-71);
- sees their own subjects on the page "My courses" (US-75);
- cancels and restores only their own lessons, one by one;
- does not create or change lessons;
- does not see the list of all students: the students of a group are shown on the page of the group.

STUDENT is a student:
- sees the schedule of their group (it is set in the filter by default) and the schedule of any group;
- sees the list of subjects (read-only: no create, edit or delete);
- sees the list of groups and the page of any group (read-only: no create, edit or delete);
- sees the list of teachers and the page of any teacher with their subjects (read-only, US-70, US-71), but not the
  schedule of a teacher;
- does not choose pairs: the schedule is linked to the group;
- does not create or change lessons;
- sees their own group on the home page (US-69), and does not see the list of all students: the students of a group
  are shown on the page of the group.

All roles can change only their own password. Users cannot change their own first name or email.

## 3. Domain model

### 3.1 Entities

```
User        // user account, common for all roles
  id, email (unique), passwordHash, passwordChangeRequired, firstName, lastName, roles, active

Role        // role name (OWNER, ADMIN, STAFF, TEACHER, STUDENT); the rights of a role are defined in code
  id, name (unique)

Student     // student profile
  id, user, group

Teacher     // teacher profile
  id, user, department

Faculty     // faculty
  id, name, shortName (short name, unique)

Department  // department
  id, name, faculty

Subject     // school subject (what the task calls a "course")
  id, name, code, department

Group       // student group; the name has three digits: the first digit is the year of study, the other two are the
            // group number in that year (e.g. 107 is year 1, 207 is year 2)
  id, name (three digits, unique inside a faculty), faculty

Room        // room
  id, name (unique inside a building), building, capacity

TimeSlot    // pair in the timetable grid: number, time and break after it (e.g. pair 1 is 08:30-10:00, break 15 min)
  id, pairNumber, startTime, endTime, breakMinutes

LessonSeries // series of repeated lessons (every week or every two weeks until a given date)
  id, lessonFrequency (EVERY_WEEK or EVERY_TWO_WEEKS), untilDate

Lesson      // one lesson
  id, subject, teacher, room, timeSlot, date, cancelled, type, series (optional)
```

### 3.2 Modeling decisions

- User and profiles. There is one account: `User`. Student and teacher are separate profiles that refer to `User`.
  Common data (name, email) is stored only in `User`.
- Schedule. There is no separate "schedule" entity. A schedule is just a list of lessons for a period, for a teacher, a
  group or a room.
- Time. A lesson has a date and a pair number (`TimeSlot`). The times of the pairs are set in one place.
- Groups in a lesson. One lesson can be for several groups (for example, a lecture). A student sees the lessons of their
  group.
- Students and lessons. A student does not choose which pairs to attend: all lessons are assigned to groups, and every
  student of a group attends all lessons of their group. There is no direct link "student - subject" or "student -
  lesson".
- Public courses. An anonymous user gets the courses from a separate service method and a separate DTO with only
  `code`, `name` and the name of the department. The entity `Subject` and the pages of the logged-in users are not used
  for it, so a field that is not allowed cannot appear on the page by mistake. The URL rule that opens `/courses` is the
  only rule that gives an anonymous user a page with data.
- Subjects of a group. The subjects ("courses") of a group are not stored: they are the different subjects of the
  lessons of this group (US-60).
- Subjects of a teacher. The subjects ("courses") of a teacher are not stored either: they are the different subjects
  of the lessons of this teacher, cancelled lessons included (US-71, US-75). A teacher gets a subject when STAFF
  assigns a lesson of this subject to the teacher (US-22, US-27).
- My courses. The page "My courses" finds the teacher profile by the account of the logged-in user (`Teacher.user`); the
  teacher is never chosen by hand. An account with the role TEACHER has a profile (it is created together with the role,
  US-33, US-41); if the profile is still missing, the page shows a message and does not fail (US-76).
- Student's group. A student belongs to at most one group.
- Groups and faculties. A group belongs to a faculty, not to a department. Group names are unique only inside a faculty,
  so "107" can exist in many faculties. They are told apart by the short name of the faculty ("FIT-107").
- Group without students. A group can exist without students, for example right after it was created, before students
  are added.
- Student and teacher without an account. A student or teacher profile is always linked to exactly one `User` account
  and cannot exist without it. The profile is created together with the account. Profiles are not deleted when a role is
  removed, they are kept for history.
- Deleting a student. Nothing refers to a student: lessons are linked to groups, and the subjects of a student are the
  subjects of the lessons of their group, they are not stored. So ADMIN or OWNER can delete a student: the profile and
  the account (with its roles) are deleted together, the student leaves the group, and the lesson history of the group
  does not change. A student whose account has other roles too (for example, STAFF) is not deleted, because the account
  is still needed. To keep a student in the history (for example, after graduation), the student is deactivated
  instead (US-48).
- Deleting a teacher. Lessons refer to a teacher, so a teacher who has lessons (past, future or cancelled) is not
  deleted: the lessons are given to another teacher first (US-27), or the teacher is deactivated to keep the history
  (US-46). A teacher without lessons is deleted by ADMIN or OWNER together with the account (with its roles), like a
  student. A teacher whose account has other roles too (for example, STAFF) is not deleted, because the account is
  still needed (US-74).
- Subjects and teachers. There is no link "subject - teacher": STAFF assigns lessons, and any teacher can teach any
  subject. A subject can exist without a teacher (while there are no lessons), and a teacher can exist without lessons.
  For the same reason there is no link "subject - group". The teacher and the groups are chosen in a lesson (US-22),
  and "assign or reassign a teacher or groups" means changing the lesson (US-27), not the subject.
- Deleting a lesson. A lesson is never deleted, it is cancelled (rule 6, US-28): it stays in the history and its pair
  becomes free. So the lesson management has no "Delete" action; "delete a lesson" means "cancel a lesson".
- My schedule. The page "My schedule" finds the profile by the account of the logged-in user, like "My courses": a
  student sees the lessons of their group (`Student.group`), a teacher sees the lessons where they are the teacher
  (`Lesson.teacher`). Nothing is chosen by hand. An account has either STUDENT or TEACHER, not both (US-42); if it
  still has both, the page shows the schedule of the teacher.
- Subject code. The `code` of a subject is not unique: two subjects may have the same code. Only the name and the code
  are required, together with the department.
- Required lesson fields. A lesson always has a subject, a teacher, a room, a pair (`TimeSlot`), a date, a type and at
  least one group. A lesson has exactly one teacher. The link to a series is optional (the application does not create series, see section 6), and `cancelled` is
  `false` by default.
- Terms. What the task calls a "course" (a school subject) is called `Subject` in this document. The words "year of
  study" mean the year of a group (the first digit of its name).
- Deleting. A record can be deleted only if nothing else refers to it (for example, a group has no students and no
  lessons, a department has no teachers and no subjects). Otherwise it cannot be deleted. To avoid changing links one by
  one by hand, a separate feature for group changes (mass re-assigning of links) will need to be implemented later. It
  is not in this specification yet.
- Links in both directions. A group knows its students, and a student knows their group.

### 3.3 Mermaid diagram

```mermaid
classDiagram
    class User {
        +Long id
        +String email
        +String passwordHash
        +boolean passwordChangeRequired
        +String firstName
        +String lastName
        +boolean active
    }
    class Role {
        +Long id
        +String name
    }
    class Student {
        +Long id
    }
    class Teacher {
        +Long id
    }
    class Faculty {
        +Long id
        +String name
        +String shortName
    }
    class Department {
        +Long id
        +String name
    }
    class Subject {
        +Long id
        +String code
        +String name
    }
    class Group {
        +Long id
        +String name
    }
    class Room {
        +Long id
        +String name
        +String building
        +int capacity
    }
    class TimeSlot {
        +Long id
        +int pairNumber
        +LocalTime startTime
        +LocalTime endTime
        +int breakMinutes
    }
    class LessonSeries {
        +Long id
        +LessonFrequency lessonFrequency
        +LocalDate untilDate
    }
    class LessonFrequency {
        <<enumeration>>
        EVERY_WEEK
        EVERY_TWO_WEEKS
    }
    class Lesson {
        +Long id
        +LocalDate date
        +LessonType type
        +boolean cancelled
    }
    class LessonType {
        <<enumeration>>
        LECTURE
        PRACTICE
        LAB
    }
    User "*" --> "*" Role : has
    Student "1" --> "1" User : user account
    Teacher "1" --> "1" User : user account
    Faculty "1" *-- "*" Department : consists of
    Faculty "1" o-- "*" Group : has
    Department "1" o-- "*" Subject : teaches
    Department "1" o-- "*" Teacher : employs
    Group "0..1" o-- "*" Student : contains
    Lesson "*" --> "1" Subject
    Lesson "*" --> "1" Teacher
    Lesson "*" --> "1" Room
    Lesson "*" --> "1" TimeSlot
    Lesson "*" --> "1..*" Group : for groups
    Lesson --> LessonType
    Lesson "*" --> "0..1" LessonSeries : belongs to
    LessonSeries --> LessonFrequency
```

### 3.4 Invariants and business rules

1. A teacher cannot teach two lessons at the same time: on one day, a teacher cannot have two lessons in the same pair.
2. A room cannot have two different lessons at the same time: on one day, in the same pair.
3. A group cannot have two different lessons at the same time: on one day, in the same pair.
4. The room must have at least as many seats as there are active students in the groups of the lesson (deactivated
   students are not counted).
   If there are not enough seats, the system only shows a warning, and the lesson can still be saved.
5. The email of a user is unique and must be valid (correct email format, for example `name@example.com`). The email is
   compared without regard to case and is stored in lower case. The password is stored only as a hash.
6. A cancelled lesson (`cancelled = true`) is not deleted and stays in the history. For rules 1-3 it does not count, so
   its pair is free. A cancelled lesson can be restored (`cancelled = false`); then rules 1-3 are checked again, because
   the pair could be taken in the meantime.
7. Only ADMIN or OWNER can create, change and cancel lessons with a past date. For other roles, past lessons are
   read-only.
   A lesson is past if its date is earlier than today. A lesson today is still not past, even if its time has already
   gone.
8. There is a break (`breakMinutes`) of 10 to 25 minutes between pairs. The next pair starts not earlier than the end of
   the previous pair plus the break.
9. A password must have at least 8 characters, at least one letter and at least one digit. This rule works when a user
   registers and when a user changes their own password.
10. A user can have several roles, and their rights are added together. If one of the roles is ADMIN or OWNER, the user
    has access to everything, no matter what other roles they have.
    The role ADMIN can be added to a user only by someone who already has the role ADMIN, or by the OWNER.
    The role OWNER is created only by the initial migration, it belongs to exactly one user, and it is not assigned or
    removed in the application.
11. Only users can be deactivated. A user with the role OWNER cannot be deactivated. All other users can be deactivated
    by ADMIN or OWNER.
    Nobody can deactivate themselves. A teacher with future lessons cannot be deactivated until these lessons are given
    to another teacher.
    Other records (groups, subjects, rooms, etc.) are not deactivated. The state "active" is stored only in
    `User.active`, and is changed only there; student and teacher profiles have no state of their own.
    A deactivated user cannot log in and is not offered in selection forms, for example is not assigned to new lessons.
    A lesson is not saved with a deactivated teacher: the service refuses it (when a lesson is changed, only if the
    teacher is replaced). The user stays in already created lessons and in the history.
12. In the filters of the schedule view, only groups that have at least one active student are shown.
    An active student is a student whose user has `active = true`; the role is not checked, and the profile and the
    group stay for history.
    All other groups (for example, after graduation) are not offered there, but their lessons stay in the history.
13. A group name has three digits: the first digit is the year of study (1-6), the other two digits are the group number
    in that year (for example, 107 is year 1, 207 is year 2).
    The name is unique only inside a faculty (different faculties can have groups with the same name).
    The year of study of a student is the first digit of the name of their group. STAFF, ADMIN and OWNER can change the
    name and the faculty of a group to fix a mistake (US-62); the lessons of the group then show the new name. A group
    is not renamed to move its students to the next year: they are moved to another group (US-38).
14. Everywhere in the application a group is shown in the format "short faculty name-group name", for example "FIT-107".
15. Passwords that are created or reset for other people are not typed by a person: the system generates a one-time
    password. Delivering it to the user (for example by email) is out of scope (section 6).
    A one-time password has no expiry time. It is considered used only when the user has set their own password.
    If the user logged in but did not finish changing the password, the one-time password can be used again. Nobody,
    including ADMIN and OWNER, can see this password.
    At the first login the user must set their own password by rule 9, and cannot work in the system without it.
    Exception: the password of the OWNER is set by an environment variable during the initial setup (section 5); for
    development the application has a default value, which must be replaced in any other environment.
    This state is stored in `User.passwordChangeRequired`. It is `true` while the user has only a one-time password:
    it is set to `true` when the system creates or resets a one-time password, and set to `false` when the user sets
    their own password. For an account whose password is chosen by the user (student registration, OWNER) it is `false`.
    While it is `true`, the user can only open the page for setting a password (US-11).

## 4. User stories

Every story is written in this form:
- **Given** - what is true at the start (who the user is and what the state of the system is);
- **When** - what the user does;
- **Then** - what must happen as a result.

Marks: ✅ - a normal successful scenario, ⚠️ - an exception or an error (for example, an empty schedule or a conflict),
⏸ - not implemented, out of scope (section 6).

Every schedule page has a drop-down list "Period" with the values "Day" and "Month", and a date field. "Day" shows the
chosen date, "Month" shows the calendar month of the chosen date. By default "Day" and today's date are selected.

### 4.1 Anonymous user

An anonymous user is a person who is not logged in.

US-1. Student registration ✅
- **Given** a person does not have an account yet,
- **When** the person enters email, first name, last name and password on the registration page,
- **Then** an account with the role STUDENT and a student profile are created (no confirmation), the person is
  redirected to the login page with the message "Your account has been created", and after the login the student sees
  the message "You are not in a group yet".

US-2. Registration errors ⚠️
- **Given** a person fills in the registration form,
- **When** the email is already taken, has a wrong format, or the password does not follow the rules,
- **Then** the system shows an error near the field and does not create the account.

US-3. Login ✅
- **Given** a user has an active account,
- **When** the user enters a correct email and password,
- **Then** the user is redirected to the home page for their roles, with a menu of all sections allowed for their roles.

US-4. Failed login ⚠️
- **Given** a user enters a wrong password, or the account is deactivated,
- **When** the user clicks "Log in",
- **Then** the system shows the general message "Wrong email or password" and does not say what exactly is wrong.

US-5. Page protection ⚠️
- **Given** a user is not logged in,
- **When** the user opens any page except the public home page (US-80), registration, login and the public list of
  courses (US-79),
- **Then** the user is redirected to the login page.

US-79. Public list of courses ✅
- **Given** a person is not logged in,
- **When** the person opens the page "Courses" (`/courses`), which is linked on the public home page (US-80),
- **Then** the person sees all courses (subjects) with code, name and department, sorted by name. The page is a separate
  view of the data, not the page "Subjects" without some columns: it has no schedule, teachers, groups or students, no
  links to their pages and no buttons "Create", "Edit" and "Delete". If there are no subjects, the page shows "There
  are no courses yet". A logged-in user who opens `/courses` is redirected to the page "Subjects" (US-57). The pages
  "Subjects" (`/subjects`), "Groups", "Teachers" and all other pages stay closed to an anonymous user (US-5).

US-80. Public home page ✅
- **Given** a person is not logged in,
- **When** the person opens the home page (`/`),
- **Then** the person sees a welcome page with a short description of the application, the buttons "Log in" and
  "Create an account", and a link to the public list of courses (US-79). The page has no data from the database. A
  logged-in user who opens `/` sees the home page for their roles (US-3, US-69) and not this page.

### 4.2 All authenticated users

These stories are for everyone who is logged in, whatever the role.

US-7. Log out ✅
- **Given** a logged-in user,
- **When** the user clicks "Log out",
- **Then** the session ends and the user is redirected to the login page.

US-81. User profile ✅
- **Given** a logged-in user,
- **When** the user clicks "User" in the header,
- **Then** the user sees the page "Profile" with their full name, email and roles, and a button "Change password" that
  opens the page of US-10. The header shows only "User" and the logout button, not the email and the roles.

US-8. Pages by role ✅
- **Given** a user is logged in with the role STUDENT,
- **When** the user opens any page of the application,
- **Then** in the menu and on pages the user sees only the sections allowed for their roles, and does not see pages of a
  teacher, STAFF or ADMIN.

US-9. Not enough rights ⚠️
- **Given** a user with the role STUDENT,
- **When** the user types in the address bar the address of a page that is not theirs, for example lesson management,
- **Then** the system returns the response 403 and shows the page "Access denied".

US-10. Change password ✅
- **Given** a logged-in user,
- **When** the user enters the correct current password and a new password that follows the rules,
- **Then** the password is changed, and active sessions on other devices end.

US-11. Login with a one-time password ✅
- **Given** a user got a one-time password,
- **When** the user logs in with this password,
- **Then** the system requires the user to set their own password by rule 9, and other pages are not available until the
  user does it.

US-12. Used one-time password ⚠️
- **Given** a user has already set their own password, so the one-time password is considered used,
- **When** the user tries to log in with it,
- **Then** the system shows the message "Wrong email or password", and ADMIN can send a new one-time password to the
  user (password reset).

US-13. Empty schedule ⚠️
- **Given** a teacher (or a student) has no lessons in the chosen period,
- **When** the user looks at the schedule,
- **Then** the system shows the message "No lessons for this period".

US-14. Cancelled lesson ⚠️
- **Given** a lesson is cancelled (`cancelled = true`),
- **When** a teacher or a student looks at it,
- **Then** it is shown with the mark "Cancelled" and is not hidden.

US-57. View the list of subjects ✅
- **Given** a logged-in user with any role,
- **When** the user opens the page "Subjects",
- **Then** the user sees all subjects with code, name and department. The buttons "Create", "Edit" and "Delete" are
  shown only to the roles that may use them: "Create" and "Edit" to STAFF, ADMIN and OWNER, "Delete" to ADMIN and OWNER.
  TEACHER and STUDENT see the list only. The rights are also checked on the server: a direct request to create, change
  or delete a subject without the right gets 403 (US-9).

US-58. Wrong subject data ⚠️
- **Given** STAFF or ADMIN fills in the form of a subject,
- **When** the name, the code or the department is empty (or the name or the code is too long),
- **Then** the system shows an error near the field and does not save the subject.

US-59. View the list of groups ✅
- **Given** a logged-in user with any role,
- **When** the user opens the page "Groups",
- **Then** the user sees all groups ("FIT-107"), sorted by faculty and name, with the faculty and the number of
  students. The buttons "Create" and "Edit" are shown only to STAFF, ADMIN and OWNER, "Delete" only to ADMIN and
  OWNER. TEACHER and STUDENT see the list only; a direct request to change a group without the right gets 403 (US-9).

US-60. View a group ✅
- **Given** a logged-in user with any role,
- **When** the user opens the page of a group,
- **Then** the user sees the name, the faculty, the number of students, the list of students (first name, last name,
  deactivated students are marked) and the subjects of the group (the different subjects of its lessons). A group
  without students shows "There are no students in this group yet"; a group without lessons shows "No subjects yet".
  A group that does not exist gives 404.

US-70. View the list of teachers ✅
- **Given** a logged-in user with any role,
- **When** the user opens the page "Teachers",
- **Then** the user sees all teachers (first name, last name, email, department, deactivated teachers are marked),
  sorted by last name and first name; the name of a teacher is a link to the page of the teacher. The button "Create" is
  shown to STAFF, ADMIN and OWNER, the buttons "Edit" and "Delete" only to ADMIN and OWNER. TEACHER and STUDENT see the
  list only; a direct request to change a teacher without the right gets 403 (US-9).

US-71. View a teacher ✅
- **Given** a logged-in user with any role,
- **When** the user opens the page of a teacher,
- **Then** the user sees the name, the email, the department, the status and the subjects of the teacher (the different
  subjects of their lessons) with code and department. A teacher without lessons shows "No courses yet". A teacher that
  does not exist gives 404. The schedule of the teacher is not on this page.

### 4.3 STUDENT

US-15. Student schedule ✅
- **Given** a user is logged in with the role STUDENT and belongs to a group,
- **When** the user opens "My schedule" and chooses "Day" or "Month" in the "Period" list,
- **Then** the user sees the lessons of their group for the chosen period; in the group filter, the user's own group is
  selected by default.

US-16. Student without a group ⚠️
- **Given** a student does not belong to any group,
- **When** the student opens the schedule,
- **Then** the student sees the message "You are not in a group yet. Contact the dean's office".

US-17. Schedule of another group for a student ⏸
- **Given** a user is logged in with the role STUDENT,
- **When** the user chooses in the filter a year of study (the first digit of the group name), another group, and "Day"
  or "Month" in the "Period" list,
- **Then** the user sees the schedule of this group (groups in the list are shown with the short faculty name, for
  example "FIT-107"); schedules of teachers and rooms are not available to the student, and the student's own group is
  selected in the filter by default.

US-69. Student sees their group ✅
- **Given** a user is logged in with the role STUDENT,
- **When** the user opens the home page,
- **Then** the user sees their group ("FIT-107") with a link to the page of the group; a student without a group sees
  "You are not in a group yet. Contact the dean's office" (US-16).

### 4.4 TEACHER

US-18. Teacher schedule ✅
- **Given** a user is logged in with the role TEACHER,
- **When** the user opens "My schedule" and chooses "Day" or "Month" in the "Period" list,
- **Then** the user sees their own lessons, sorted by date and pair number, with subject, room and groups.

US-19. Schedule of a group, teacher or room ⏸
- **Given** a user is logged in with the role TEACHER, STAFF or ADMIN,
- **When** the user chooses a group, teacher or room, and "Day" or "Month" in the "Period" list (groups in the list are
  shown with the short faculty name, for example "FIT-107"),
- **Then** the user sees the matching schedule.

US-20. Teacher cancels a lesson ✅
- **Given** there is a lesson taught by this teacher (TEACHER), and its date is not past,
- **When** the teacher cancels it,
- **Then** the lesson gets `cancelled = true`, and students see it with the status "Cancelled".

US-21. Cancelling someone else's lesson ⚠️
- **Given** there is a lesson taught by another teacher,
- **When** a TEACHER tries to cancel it,
- **Then** the system refuses: a teacher can cancel and restore only their own lessons.

US-75. My courses ✅
- **Given** a user is logged in with the role TEACHER,
- **When** the user opens the page "My courses",
- **Then** the user sees only their own subjects (the different subjects of their lessons, US-71) with code and
  department, sorted by name; the subjects of other teachers are not shown. A teacher without lessons sees
  "You have no courses yet". The teacher is found by the account of the user and is not chosen. Users without the role
  TEACHER get 403.

US-76. Teacher account without a profile ⚠️
- **Given** a user has the role TEACHER, but no teacher profile is linked to the account,
- **When** the user opens the page "My courses" or "My schedule",
- **Then** the page does not fail and shows "Your account is not linked to a teacher profile. Contact the dean's
  office".

### 4.5 STAFF

The allowed actions (✅) in this section are also available to ADMIN, and the limits (⚠️) are only for STAFF.

US-77. List of lessons ✅
- **Given** a user with the role STAFF, ADMIN or OWNER,
- **When** the user opens the page "Lessons" and chooses "Day" or "Month" in the "Period" list,
- **Then** the user sees all lessons of the period, sorted by date and pair number, with subject, type, teacher, room,
  groups and status; cancelled lessons are marked. From this page the user creates, changes and cancels lessons
  (US-22, US-27, US-28). TEACHER and STUDENT do not have this page (403): they see their lessons on "My schedule".

US-22. Create a lesson ✅
- **Given** a user with the role STAFF or ADMIN,
- **When** the user chooses subject, teacher, room, groups, date, pair and lesson type (lecture, practice, lab) and
  saves,
- **Then** the lesson is created (`cancelled = false`) and appears in the schedules of the teacher and the groups.

US-23. Create repeated lessons ⏸
- **Given** a user with the role STAFF or ADMIN is creating a lesson,
- **When** the user turns on repeating (every week or every two weeks) and gives an end date,
- **Then** the system creates a separate lesson for every date of the series, and each of them can be changed or
  cancelled separately.

US-24. Conflict in a series ⏸
- **Given** on one or more dates of the series the teacher, the room or a group is already busy,
- **When** STAFF or ADMIN saves the series,
- **Then** the system creates no lessons at all and shows the list of dates with conflicts.

US-25. Teacher conflict ⚠️
- **Given** a teacher already has a lesson on this date and pair,
- **When** STAFF or ADMIN tries to create one more,
- **Then** the system rejects saving and tells which lesson is in conflict.

US-26. Room or group conflict ⚠️
- **Given** a room (or a group) is busy on this date and pair,
- **When** STAFF or ADMIN tries to create a lesson,
- **Then** the system rejects saving and explains why.

US-27. Edit a lesson ✅
- **Given** there is a lesson in the future,
- **When** STAFF or ADMIN changes the subject, teacher, groups, room, date, pair or lesson type,
- **Then** the changes are saved after the conflicts are checked again.

US-28. Cancel a lesson ✅
- **Given** there is a lesson whose date is not past,
- **When** STAFF or ADMIN cancels it,
- **Then** the lesson gets `cancelled = true`, and its slot is free for new lessons.

US-78. Restore a cancelled lesson ✅
- **Given** there is a cancelled lesson whose date is not past,
- **When** STAFF, ADMIN or OWNER restores it, or the teacher of the lesson restores it on "My schedule",
- **Then** the lesson gets `cancelled = false` and appears in the schedules again, if the teacher, the room and the
  groups are free at that date and pair; otherwise nothing is saved and the system says what is busy (rules 1-3).
  Restoring a lesson that is not cancelled changes nothing. A past lesson is restored only by ADMIN or OWNER (rule 7).
  A teacher cannot restore the lesson of another teacher (see US-21).

US-29. Cancel a whole series ⏸
- **Given** there is a series of repeated lessons with future dates,
- **When** STAFF, ADMIN or a teacher cancels the series (a teacher cancels only the lessons of the series that they
  teach themselves),
- **Then** all future lessons of the series (for a teacher, only their own lessons) get `cancelled = true`, and past
  lessons do not change.

US-30. Lesson in the past ⚠️
- **Given** the date of a lesson is already past,
- **When** STAFF or TEACHER tries to change or cancel it,
- **Then** the system does not allow the change.

US-31. Create a lesson with a past date ⚠️
- **Given** a user with the role STAFF,
- **When** the user tries to create a lesson with a date that is already past,
- **Then** the system does not allow saving; only ADMIN can create such a lesson.

US-32. Room is too small ⏸
- **Given** the number of active students in the groups is bigger than the capacity of the room,
- **When** STAFF or ADMIN saves the lesson,
- **Then** the system shows the warning "The room has fewer seats than students", but the lesson is saved.

US-33. Create a teacher (separate form) ✅
- **Given** a user with the role STAFF, ADMIN or OWNER,
- **When** the user opens the separate form "Create teacher" and enters email, first name, last name and department,
- **Then** an account with the role TEACHER and a teacher profile are created, and the system generates a one-time
  password (rule 15). The role TEACHER is assigned automatically and is not chosen in the form. Delivering the password
  to the teacher is out of scope (section 6).

US-34. Duplicate email ⚠️
- **Given** a user with this email already exists,
- **When** ADMIN or STAFF tries to create one more,
- **Then** the system shows a validation error.

US-35. STAFF does not manage users ⚠️
- **Given** a user with the role STAFF,
- **When** the user opens the user management page (changing roles, deactivation, creating STAFF and ADMIN),
- **Then** the user gets 403. The only exceptions are the forms "Create teacher" and "Create student" (US-64), which are
  available to STAFF.

US-36. Manage groups and their students ✅
- **Given** STAFF or ADMIN,
- **When** the user creates a group and adds students to it,
- **Then** the students see the schedule of this group.

US-37. Move a student ✅
- **Given** a student belongs to group A,
- **When** STAFF or ADMIN moves the student to group B,
- **Then** the schedule of the student changes to the schedule of group B, and the lesson history of group A does not
  change.

US-38. Move the students of a group to the next year ✅
- **Given** there is group A (for example, 107) and group B of the same faculty whose first digit is one more (for
  example, 208),
- **When** STAFF or ADMIN moves all students of group A to group B,
- **Then** all active students of group A move to group B, the names of both groups do not change, and the past lessons
  of group A stay with it in the history; if group B is not from the next year or is from another faculty, the system
  refuses.

US-72. Wrong teacher data ⚠️
- **Given** STAFF, ADMIN or OWNER fills in the form "Create teacher" (or ADMIN or OWNER changes the data of a teacher,
  US-73),
- **When** the first name, the last name or the email is empty or too long, the email has a wrong format, a user with
  this email already exists (US-34), or the department is not chosen,
- **Then** the system shows an error near the field and does not save the teacher.

US-61. Wrong group data ⚠️
- **Given** STAFF or ADMIN fills in the form of a group (create or edit),
- **When** the name is empty or is not three digits with the first digit 1-6, the faculty is not chosen, or the faculty
  already has a group with this name,
- **Then** the system shows an error near the field and does not save the group.

US-62. Edit a group ✅
- **Given** STAFF or ADMIN, and there is a group with a mistake in its name or faculty,
- **When** the user changes the name or the faculty of the group,
- **Then** the changes are saved after the checks of US-61; the students and the lessons stay with the group.

US-63. Remove a student from a group ✅
- **Given** a student belongs to a group,
- **When** STAFF or ADMIN removes the student from the group,
- **Then** the student has no group and sees "You are not in a group yet" (US-16); the lesson history of the group does
  not change. Only active students without this group are offered for adding to a group (US-36, US-37).

US-64. Create a student (separate form) ✅
- **Given** a user with the role STAFF, ADMIN or OWNER,
- **When** the user opens the form "Create student" and enters email, first name, last name and, if needed, a group,
- **Then** an account with the role STUDENT and a student profile are created; the role STUDENT is assigned
  automatically and is not chosen in the form. The system generates a one-time password (rule 15). Delivering it to
  the student is out of scope (section 6).

US-65. Wrong student data ⚠️
- **Given** STAFF, ADMIN or OWNER fills in the form "Create student" (or ADMIN or OWNER changes the data of a student,
  US-50),
- **When** the first name, the last name or the email is empty or too long, the email has a wrong format, or a user with
  this email already exists,
- **Then** the system shows an error near the field and does not save the student.

US-66. List of students ✅
- **Given** a user with the role STAFF, ADMIN or OWNER,
- **When** the user opens the page "Students",
- **Then** the user sees the students (first name, last name, email, group "FIT-107" or "No group", deactivated students
  are marked), sorted by last name and first name and shown by pages (20 students on a page). The filter "Group" shows
  all students, only the students without a group, or the students of one group. TEACHER and STUDENT do not have this
  page (403); they see the students of a group on the page of the group (US-60).

US-67. Assign a student to a group from the list ✅
- **Given** STAFF, ADMIN or OWNER is on the page "Students",
- **When** the user chooses "Assign to a group" for a student and chooses a group,
- **Then** the student is added to the group, or moved to it from another group (US-37); the user can also remove the
  student from the group (US-63). The same rules as on the page of the group work: a deactivated student is not
  assigned.

US-39. Create and change reference data ✅
- **Given** STAFF or ADMIN,
- **When** the user creates or changes a faculty, department, subject, room or pair,
- **Then** the changes are available in all selection forms.

### 4.6 ADMIN

ADMIN can do everything STAFF can do (section 4.5), and also:

US-40. Add and remove roles ✅
- **Given** a user with the role ADMIN,
- **When** the user adds the role STAFF or ADMIN to a user in the admin panel, or removes such a role (for example, adds
  STAFF to a teacher),
- **Then** the rights of the user change at the next login and the menu matches all their roles.

The admin panel changes only the roles STAFF and ADMIN. The roles STUDENT and TEACHER need a profile (a group, a
department), so they are not added or removed in this list: a student gets STUDENT by registration (US-1), a teacher
gets TEACHER by "Create teacher" or by US-41. The role OWNER cannot be added, removed or changed (US-55). When the role
STUDENT is removed in the future, the student profile is not deleted but kept for history (if the role is added again,
the profile is restored).

US-41. Add the role TEACHER ✅
- **Given** there is a user without the roles STUDENT and TEACHER (for example, STAFF),
- **When** ADMIN adds the role TEACHER and gives a department,
- **Then** TEACHER is added to the existing roles and a teacher profile with this department is created; without a
  department the role is not added.

US-42. Add the role TEACHER to a student ⚠️
- **Given** a user has the role STUDENT,
- **When** ADMIN tries to add the role TEACHER to this user,
- **Then** the system refuses and suggests creating a new account for the teacher with the form "Create teacher".

US-43. Remove the role TEACHER ⚠️
- **Given** a teacher has future lessons,
- **When** ADMIN tries to remove the role TEACHER from this teacher,
- **Then** the system refuses and suggests giving these lessons to another teacher first.

US-44. Admin edits a past lesson ✅
- **Given** the date of a lesson is already past,
- **When** ADMIN changes or cancels the lesson,
- **Then** the changes are saved after the conflicts are checked.

US-45. Create STAFF and ADMIN ✅
- **Given** a user with the role ADMIN,
- **When** the user creates an account with the role STAFF or ADMIN,
- **Then** the account is created, and the system generates a one-time password (rule 15); STAFF does not have
  this right. Delivering the password to the new user is out of scope (section 6).

US-46. Deactivate a user ✅
- **Given** there is an active user who is not the OWNER and is not the ADMIN themselves,
- **When** ADMIN deactivates this user,
- **Then** the user gets `active = false`, cannot log in any more, and their past lessons are kept.

US-47. Activate a user again ✅
- **Given** there is a deactivated user,
- **When** ADMIN or OWNER activates the user,
- **Then** the user gets `active = true` and can log in again; the profile, the group and the lessons stay as they were.

US-48. Graduation of students ✅
- **Given** the students of a group have finished their studies,
- **When** ADMIN or OWNER deactivates these students (STAFF cannot do it),
- **Then** they cannot log in any more, their lessons stay in the history, and the group disappears from the schedule
  selection lists when it has no active students left.

US-49. Deactivate a teacher with future lessons ⚠️
- **Given** a teacher has future lessons,
- **When** ADMIN tries to deactivate this teacher,
- **Then** the system refuses and suggests giving these lessons to another teacher first.

US-50. Admin changes user data ✅
- **Given** a user with the role ADMIN, and there is a user with a mistake in their data,
- **When** ADMIN changes first name, last name or email of this user,
- **Then** the changes are saved after the email is checked (unique and correct format, rule 5).

US-51. Admin resets a password ✅
- **Given** a user with the role ADMIN, and there is a user who forgot their password,
- **When** ADMIN clicks "Reset password" next to this user,
- **Then** the system generates a one-time password (rule 15), the old password
  stops working, and ADMIN does not see the new password. Delivering the password to the user is out of scope
  (section 6). ADMIN cannot reset the password of the OWNER or their own one.

US-52. Delete a record that is referenced ⚠️
- **Given** other records refer to a group, subject, room, department or faculty (lessons, students, teachers,
  subjects),
- **When** ADMIN tries to delete it,
- **Then** the system refuses, stays on the list page and shows a message that explains that the references must be
  removed first (for a subject: the lessons that use it). A convenient mass re-assigning of links (group changes) will
  need a separate feature, which does not exist yet. Deleting is done with a POST request after a confirmation.

US-53. Delete a record without references ✅
- **Given** nothing refers to a group, subject, room, department or faculty,
- **When** ADMIN deletes it,
- **Then** the record is deleted; STAFF does not have this right.

US-73. Edit a teacher ✅
- **Given** a user with the role ADMIN or OWNER, and there is a teacher with a mistake in their data,
- **When** the user changes the first name, the last name, the email or the department of the teacher,
- **Then** the changes are saved after the checks of US-72 (the teacher's own email is not counted as taken); the
  lessons stay with the teacher. STAFF does not have this right (403).

US-74. Delete a teacher ✅
- **Given** a user with the role ADMIN or OWNER, and a teacher without lessons whose account has only the role TEACHER,
- **When** the user deletes the teacher after a confirmation (a POST request),
- **Then** the profile and the account are deleted. A teacher with lessons (past, future or cancelled) or whose account
  has other roles too is not deleted, and the system explains why: the lessons must be given to another teacher first,
  or the teacher can be deactivated (US-46). STAFF does not have this right (403).

US-68. Delete a student ✅
- **Given** a user with the role ADMIN or OWNER, and a student whose account has only the role STUDENT,
- **When** the user deletes the student after a confirmation (a POST request),
- **Then** the profile and the account are deleted, the student leaves their group, and the lesson history of the group
  does not change. A student whose account has other roles too is not deleted, and the system explains why. STAFF does
  not have this right (403).

### 4.7 OWNER

OWNER can do everything ADMIN can do (section 4.6). Special rules:

US-54. Owner deactivates users ✅
- **Given** a user with the role OWNER,
- **When** the OWNER deactivates any other user, including an ADMIN,
- **Then** this user cannot log in any more, and their data and actions stay in the history.

US-55. Owner protection ⚠️
- **Given** a user with the role STAFF, ADMIN or OWNER,
- **When** the user tries to deactivate a user with the role OWNER, or to change their roles or data (first name, last
  name, email),
- **Then** the system refuses: the OWNER cannot be deactivated or changed.

US-56. Self-deactivation ⚠️
- **Given** a logged-in user,
- **When** the user tries to deactivate their own account,
- **Then** the system refuses: nobody can deactivate themselves.

## 5. Tech stack & constraints

- Java 25 (LTS)
- Spring Boot 4.x
- Spring MVC + Thymeleaf (server-side rendering, no SPA)
- Spring Data JPA (Hibernate)
- Spring Security, login form, BCrypt passwords, CSRF enabled
- Flyway (the schema is changed only by migrations, `ddl-auto=validate`)
- PostgreSQL, started with Docker Compose
- Bootstrap 5
- Maven
- JUnit 5, Spring Boot Test; integration tests run on PostgreSQL (H2 is not used): locally on the database from
  Docker Compose, in CI on a PostgreSQL service of the GitLab job

Constraints:
- Internationalization (i18n): all interface texts (labels, menus, error and warning messages) come from message files.
  There are no hard-coded texts in code or templates.
  The interface is in English only; a second language and a language drop-down list are out of scope (section 6).
  Data that users type (names of faculties, subjects, people, etc.) is not translated.
- Architecture: `controller → service → repository`; entities are not returned from controllers directly, only DTOs.
- Secrets (database passwords, keys) are not stored in the repository; configuration is done with environment variables.
- Server-side input validation (Bean Validation) is required.
- The application does not send emails: delivering one-time passwords is out of scope (section 6).
- Initial data (OWNER, the pair grid) is created by a Flyway migration. The email and the password of the OWNER come
  from the environment variables OWNER_EMAIL and OWNER_PASSWORD. Only for development, `application.yaml` has default
  values (`owner@university.example`, `Password1`); in any other environment they must be set by the variables, and the
  password is stored only as a BCrypt hash.

## 6. Out of scope

- Closing a room for repair or other blocking: there is no special feature. It is planned to do this when needed with
  group changes or by manual editing.
- Password recovery by email.
- Delivering one-time passwords to users (sending an email through SMTP, a test mail server in Docker Compose): the
  system generates the password and stores only its hash, but nobody receives it, so an account that was created or
  reset by another person cannot log in until the delivery is added.
- Choosing the interface language (the former US-6): the interface is in English, the texts are kept in message files,
  so a translation can be added later.
- Grades, attendance journal, homework, exams, exam sheets.
- Not implemented user stories, which are kept in section 4 with the mark ⏸ as a plan:
  - the schedule of any group for a student, and the schedule of a group, teacher or room for a teacher, STAFF and ADMIN
    (US-17, US-19): the schedule of a person is on "My schedule", and the lists of lessons of STAFF and ADMIN show all
    lessons of a day or a month; a filter by a group, a teacher or a room is not made;
  - repeated lessons: creating a series, the conflicts in a series and cancelling a whole series (US-23, US-24, US-29):
    lessons are created, changed and cancelled one by one; the model has an optional link to a series, but the
    application does not create series;
  - the warning "The room has fewer seats than students" (US-32): the capacity of a room is not compared with the number
    of students.
- Import/export (Excel, iCal, PDF), integrations with Google Calendar.
- Notifications about schedule changes (email, push, messengers). The application sends no email.
- Several universities, several campuses and several time zones.
- Login with external providers (SSO, OAuth).

## 7. Open questions

There are no open questions.
