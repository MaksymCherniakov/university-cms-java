# Feature: course management (Subjects)

In this project a "course" is a `Subject` (SPEC section 3.2). Source stories: US-9, US-39, US-52, US-53, US-57, US-58.

## Features to implement

### F1. List of subjects (US-57)
Given a user is logged in with any role (ADMIN, OWNER, STAFF, TEACHER, STUDENT)
* the user can open `/subjects` and see all subjects with code, name and department, sorted by name;
* the page shows a message when there are no subjects.

The forms of creating, editing and deleting are modal windows on the list page, there are no separate pages for them.

### F2. Create a subject (US-39, US-58)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees the button "Create", and it opens a modal window with the form;
* the user can save a subject with name, code and department;
* if the name, the code or the department is empty (or too long), the list page is shown again with the window open
  and an error near the field; nothing is saved and the typed values stay.

### F3. Edit a subject (US-39, US-58)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees an icon button (a pencil) in every row; a tooltip "Edit" is shown when the mouse is over it;
* the button opens the same modal window, filled with the name, the code and the department of the subject;
* the same validation as in F2 is used; a subject that does not exist gives 404.

### F4. Delete a subject (US-52, US-53)
Given a user is logged in with the role ADMIN or OWNER
* the user sees an icon button (a trash can) in every row with the tooltip "Delete";
* the button opens a modal window that asks for the confirmation with the name of the subject, and the subject is
  deleted with a POST request (HTML forms have no DELETE);
* if lessons use the subject, it is not deleted, and the list page stays and shows a message about it.

Given a user is logged in with the role STAFF
* the user does not see the button "Delete" and its window, and a direct POST request gets 403.

### F5. Access by role (US-8, US-9)
Given a user is logged in with the role TEACHER or STUDENT
* the user sees the list only: no "Create" button, no icon buttons, no "Actions" column and no modal windows in the
  page;
* direct requests to create, change or delete a subject get 403 and the page "Access denied".

Given a user is not logged in
* every `/subjects` request redirects to the login page.

Access is checked in three places: URL rules in `SecurityConfig`, `@PreAuthorize` on the methods of `SubjectController`,
and hiding the buttons and the windows in the template (`sec:authorize`).

## Access by role

| Action | OWNER | ADMIN | STAFF    | TEACHER  | STUDENT  |
|--------|-------|-------|----------|----------|----------|
| List   | Yes   | Yes   | Yes      | Yes      | Yes      |
| Create | Yes   | Yes   | Yes      | No (403) | No (403) |
| Edit   | Yes   | Yes   | Yes      | No (403) | No (403) |
| Delete | Yes   | Yes   | No (403) | No (403) | No (403) |

OWNER has the same rights as ADMIN (SPEC section 2). An anonymous user is redirected to the login page for every action.

## Not part of this feature

* Assigning a teacher or groups to a subject. There is no link "subject - teacher" and "subject - group" in the model
  (SPEC 3.2). The teacher and the groups are chosen in a lesson (US-22, US-27), so this is covered by the lessons.
* A unique subject code: the code is not unique.
* Other interface languages: out of scope, all texts stay in `messages.properties`.

## Steps

- [x] 1. features.md and the SPEC update
- [x] 2. List: access for every logged-in user, controller tests
- [x] 3. Create: modal window, validation, `@PreAuthorize`, tests
- [x] 4. Edit: the same modal window, tests
- [x] 5. Delete: confirmation window, POST, message for a used subject, tests
- [ ] 6. Check in the browser under OWNER, ADMIN, STAFF, TEACHER and STUDENT, merge into `main`

---

# Feature: group management (Groups)

Source stories: US-9, US-16, US-36, US-37, US-52, US-53, US-59, US-60, US-61, US-62, US-63; rules 11-14.
A group is shown everywhere as "short faculty name-group name", for example "FIT-107" (rule 14).

## Features to implement

### F1. List of groups (US-59)
Given a user is logged in with any role (ADMIN, OWNER, STAFF, TEACHER, STUDENT)
* the user can open `/groups` and see all groups ("FIT-107") with the faculty and the number of students, sorted by
  faculty and name; the name of a group is a link to the group page;
* the page shows a message when there are no groups.

The forms of creating, editing and deleting are modal windows on the list page, as for subjects.

### F2. Group page (US-60)
Given a user is logged in with any role
* the user can open `/groups/{id}` and see the name, the faculty, the number of students, the students (deactivated
  ones are marked) and the subjects of the group (the different subjects of its lessons, one query);
* a group without students shows "There are no students in this group yet", a group without lessons shows
  "No subjects yet";
* a group that does not exist gives 404.

### F3. Create a group (US-36, US-61)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees the button "Create", and it opens a modal window with the name and the faculty;
* the name must be three digits with the first digit 1-6, the faculty is required, and the name is unique inside the
  faculty (the same name in another faculty is allowed);
* with an error, the list page is shown again with the window open and the error near the field; nothing is saved and
  the typed values stay. A duplicate name is shown as a field error, not as a 500 page.

### F4. Edit a group (US-62, US-61)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees an icon button (a pencil, tooltip "Edit") in every row, and it opens the same modal window filled with
  the name and the faculty;
* the same validation as in F3 is used; the group itself is not counted as a duplicate;
* the students and the lessons stay with the group; a group that does not exist gives 404.

### F5. Students of a group (US-36, US-37, US-63)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* on the group page the user can add a student: the list offers only active students who are not in this group, a
  student from another group is shown with that group and is moved (US-37);
* the user can remove a student from the group (the student has no group after that).

### F6. Delete a group (US-52, US-53)
Given a user is logged in with the role ADMIN or OWNER
* the user sees an icon button (a trash can, tooltip "Delete") in every row; it opens a confirmation window with the
  name of the group, and the group is deleted with a POST request;
* if the group has students or lessons, it is not deleted, and the list page shows a message that they must be removed
  first (the students are removed in F5, the lessons stay in the history, so such a group is never deleted).

Given a user is logged in with the role STAFF
* the user does not see the button "Delete" and its window, and a direct POST request gets 403.

### F7. Access by role (US-8, US-9)
Given a user is logged in with the role TEACHER or STUDENT
* the user sees the list and the group pages only: no "Create" button, no icon buttons, no "Actions" column, no forms
  for students and no modal windows in the page;
* direct requests to create, change or delete a group or to add or remove a student get 403 and the page
  "Access denied".

Given a user is not logged in
* every `/groups` request redirects to the login page.

Access is checked in three places: URL rules in `SecurityConfig`, `@PreAuthorize` on the methods of `GroupController`,
and hiding the buttons, forms and windows in the templates (`sec:authorize`).

## Access by role

| Action                    | OWNER | ADMIN | STAFF    | TEACHER  | STUDENT  |
|---------------------------|-------|-------|----------|----------|----------|
| List, group page          | Yes   | Yes   | Yes      | Yes      | Yes      |
| Create                    | Yes   | Yes   | Yes      | No (403) | No (403) |
| Edit                      | Yes   | Yes   | Yes      | No (403) | No (403) |
| Add or remove a student   | Yes   | Yes   | Yes      | No (403) | No (403) |
| Delete                    | Yes   | Yes   | No (403) | No (403) | No (403) |

## Edge cases and their tests

| Case                                              | Expected                                  |
|---------------------------------------------------|-------------------------------------------|
| No groups                                         | message "There are no groups yet"         |
| Group without students / without lessons          | messages on the group page                |
| Name "107" in another faculty                     | saved                                     |
| Name "107" in the same faculty (create or edit)   | error near the name                       |
| Name "007", "707", "10", "abc", empty             | error near the name                       |
| Edit keeps its own name                           | saved, not a duplicate                    |
| Delete a group with students or with lessons      | not deleted, message on the list page     |
| Delete an empty group                             | deleted                                   |
| Group id that does not exist                      | 404                                       |
| Deactivated student                               | marked in the group, not offered to add   |

## Not part of this feature

* Moving all students of a group to the next year (US-38): a separate feature.
* The schedule of a group (US-17, US-19): not implemented, out of scope (SPEC section 6).
* Other interface languages: out of scope, all texts stay in `messages.properties`.

---

# Feature: student management (Students)

Source stories: US-1, US-16, US-36, US-37, US-48, US-50, US-60, US-63, US-64, US-65, US-66, US-67, US-68, US-69;
rules 5, 11, 14, 15. A group is shown as "FIT-107" (rule 14).

## Features to implement

### F1. List of students (US-66)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user can open `/students` and see the students with the name, the email, the group ("FIT-107" or "No group") and
  the status (deactivated students are marked), sorted by last name and first name;
* the list is shown by pages of 20 students (`?page=N`) with the links "Previous", the page numbers and "Next";
* the filter "Group" shows all students (`?group=all`, the default), only the students without a group (`?group=none`)
  or the students of one group (`?group={id}`); the filter stays when the user goes to another page;
* the page shows a message when there are no students (or no students for the filter).

The forms of creating, editing, assigning and deleting are modal windows on the list page, as for subjects and groups.

### F2. Create a student (US-64, US-65)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees the button "Create", and it opens a modal window with the first name, the last name, the email and the
  group (not required, "No group" by default);
* an account with the role STUDENT and a student profile are created; the system generates a one-time password, and
  `passwordChangeRequired` is `true` (rule 15);
* if a field is empty or too long, the email has a wrong format or is already taken (rule 5: compared without case), the
  list page is shown again with the window open and the error near the field; nothing is saved and the typed values
  stay.

### F3. Edit the data of a student (US-50, US-65)
Given a user is logged in with the role ADMIN or OWNER
* the user sees an icon button (a pencil, tooltip "Edit") in every row, and it opens the same window filled with the
  first name, the last name and the email (the group is changed in F4, not here);
* the same validation as in F2 is used; the student's own email is not counted as taken; a student that does not exist
  gives 404.

Given a user is logged in with the role STAFF
* the user does not see the pencil and its window, and a direct POST request gets 403.

### F4. Assign a student to a group (US-36, US-37, US-63, US-67)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees an icon button "Assign to a group" in every row; it opens a modal window with the current group of the
  student and the list of groups;
* choosing a group adds the student to it, or moves the student from the current group (US-37);
* the user can remove the student from the group ("Remove from group"), then the student has no group;
* a deactivated student is not assigned: the button is not shown, and a direct request gives an error message;
* after the action the list page is shown again with the same filter and page and a message about the result.

The same service methods are used as on the page of a group, so the rules are the same in both places.

### F5. Delete a student (US-68)
Given a user is logged in with the role ADMIN or OWNER
* the user sees an icon button (a trash can, tooltip "Delete") in every row; it opens a confirmation window with the
  name of the student, and the student is deleted with a POST request;
* the profile, the account and its roles are deleted; the student leaves the group, the lessons of the group stay;
* a student whose account has other roles too (for example, STAFF) is not deleted, and the list page shows a message
  about it.

Given a user is logged in with the role STAFF
* the user does not see the trash can and its window, and a direct POST request gets 403.

### F6. Student sees their group (US-16, US-69)
Given a user is logged in with the role STUDENT
* on the home page the user sees "Your group: FIT-107" with a link to the page of the group;
* a student without a group sees "You are not in a group yet. Contact the dean's office".

Given a user is logged in with the role ADMIN, OWNER, STAFF, TEACHER or STUDENT
* the user can open the page of any group and see all its students, read-only (US-60, done in the groups feature;
  here only the tests by role are added).

### F7. Access by role (US-8, US-9, US-35)
Given a user is logged in with the role TEACHER or STUDENT
* the user does not see the menu item "Students", and every `/students` request gets 403 and the page
  "Access denied".

Given a user is not logged in
* every `/students` request redirects to the login page.

Access is checked in three places: URL rules in `SecurityConfig`, annotations with `@PreAuthorize` on the methods of
`StudentController`, and hiding the buttons and the windows in the template (`sec:authorize`).

## Access by role

| Action                                  | OWNER | ADMIN | STAFF    | TEACHER  | STUDENT  |
|-----------------------------------------|-------|-------|----------|----------|----------|
| List of students (filter, pages)        | Yes   | Yes   | Yes      | No (403) | No (403) |
| Create a student                        | Yes   | Yes   | Yes      | No (403) | No (403) |
| Edit the data of a student              | Yes   | Yes   | No (403) | No (403) | No (403) |
| Assign, move, remove from a group       | Yes   | Yes   | Yes      | No (403) | No (403) |
| Delete a student                        | Yes   | Yes   | No (403) | No (403) | No (403) |
| Students of a group (page of the group) | Yes   | Yes   | Yes      | Yes      | Yes      |
| Own group on the home page              | -     | -     | -        | -        | Yes      |

## Edge cases and their tests

| Case                                                 | Expected                                    |
|------------------------------------------------------|---------------------------------------------|
| No students / no students for the filter             | message on the list page                    |
| Filter "No group"                                    | only students without a group               |
| Page number after the last page                      | message "No students found for this filter" |
| Page number below zero                               | the first page                              |
| Page number that is not a number                     | 400                                         |
| Filter that is not "all", "none" or a number         | 404                                         |
| Filter with an id of a group that does not exist     | message "No students found for this filter" |
| More than 20 students                                | 20 on the page, links to the other pages    |
| Create with a taken email (other case of letters)    | error near the email                        |
| Create without a group                               | saved, "No group"                           |
| Create with a group that does not exist              | 404, neither account nor student is saved   |
| Edit keeps its own email                             | saved, not a duplicate                      |
| Assign to the current group                          | nothing changes, no error                   |
| Move from group A to group B                         | in B, not in A; lessons of A do not change  |
| Assign a deactivated student                         | not assigned, error message                 |
| Assign without a chosen group                        | not assigned, error message                 |
| Remove from a group the student is not in            | 404                                         |
| Delete a student with other roles                    | not deleted, message on the list page       |
| Student or group id that does not exist              | 404                                         |
| Student without a group on the home page             | "You are not in a group yet..."             |

## Not part of this feature

* Sending the one-time password by email (rule 15, US-51): there is no mail in the project yet, it is a separate
  feature. Until then a created student cannot log in.
* Self-registration of a student (US-1, US-2): a separate feature.
* Deactivating and activating students (US-46, US-47, US-48): it belongs to user management.
* Moving all students of a group to the next year (US-38): a separate feature.
* Other interface languages: out of scope, all texts stay in `messages.properties`.

---

# Feature: teacher management (Teachers)

Source stories: US-9, US-33, US-34, US-46, US-51, US-70, US-71, US-72, US-73, US-74, US-75, US-76; rules 5, 15.
A "course" of a teacher is a `Subject`. The courses of a teacher are not stored: they are the different subjects of the
lessons of the teacher (SPEC section 3.2). Assigning or reassigning a teacher to a course means changing a lesson.

## Features to implement

### F1. List of teachers (US-70)
Given a user is logged in with any role (ADMIN, OWNER, STAFF, TEACHER, STUDENT)
* the user can open `/teachers` and see all teachers with the name, the email, the department and the status
  (deactivated teachers are marked), sorted by last name and first name; the name of a teacher is a link to the page
  of the teacher;
* the page shows a message when there are no teachers.

The forms of creating, editing and deleting are modal windows on the list page, as for subjects, groups and students.

### F2. Teacher page (US-71)
Given a user is logged in with any role
* the user can open `/teachers/{id}` and see the name, the email, the department, the status and the courses of the
  teacher (the different subjects of their lessons, cancelled lessons included, one query) with code and department,
  sorted by name;
* a teacher without lessons shows "No courses yet"; a teacher that does not exist gives 404.

### F3. Create a teacher (US-33, US-34, US-72)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees the button "Create", and it opens a modal window with the first name, the last name, the email and the
  department;
* an account with the role TEACHER and a teacher profile are created; the system generates a one-time password, and
  `passwordChangeRequired` is `true` (rule 15);
* if a field is empty or too long, the email has a wrong format or is already taken (rule 5: compared without case), or
  the department is not chosen, the list page is shown again with the window open and the error near the field;
  nothing is saved and the typed values stay.

### F4. Edit a teacher (US-73, US-72)
Given a user is logged in with the role ADMIN or OWNER
* the user sees an icon button (a pencil, tooltip "Edit") in every row, and it opens the same window filled with the
  first name, the last name, the email and the department;
* the same validation as in F3 is used; the teacher's own email is not counted as taken; the lessons stay with the
  teacher; a teacher that does not exist gives 404.

Given a user is logged in with the role STAFF
* the user does not see the pencil and its window, and a direct POST request gets 403.

### F5. Delete a teacher (US-74)
Given a user is logged in with the role ADMIN or OWNER
* the user sees an icon button (a trash can, tooltip "Delete") in every row; it opens a confirmation window with the
  name of the teacher, and the teacher is deleted with a POST request;
* the profile, the account and its roles are deleted;
* a teacher with lessons (past, future or cancelled) is not deleted, and the list page shows a message that the
  lessons must be given to another teacher first or the teacher can be deactivated;
* a teacher whose account has other roles too (for example, STAFF) is not deleted, and the list page shows a message
  about it.

Given a user is logged in with the role STAFF
* the user does not see the trash can and its window, and a direct POST request gets 403.

### F6. My courses (US-75, US-76)
Given a user is logged in with the role TEACHER
* the user sees the menu item "My courses" and can open `/my-courses`;
* the page shows only the courses of this teacher (the different subjects of their lessons, as in F2), not the
  courses of other teachers; the teacher is found by the account of the logged-in user (`Teacher.user`), it is not
  chosen on the page;
* a teacher without lessons sees "You have no courses yet";
* an account with the role TEACHER without a teacher profile sees "Your account is not linked to a teacher profile.
  Contact the dean's office", and the page does not fail.

Given a user is logged in without the role TEACHER (OWNER, ADMIN, STAFF, STUDENT)
* the user does not see the menu item "My courses", and `/my-courses` gets 403 and the page "Access denied".

### F7. Access by role (US-9)
Given a user is logged in with the role TEACHER or STUDENT
* the user sees the list and the teacher pages only: no "Create" button, no icon buttons, no "Actions" column and no
  modal windows in the page;
* direct requests to create, change or delete a teacher get 403 and the page "Access denied".

Given a user is not logged in
* every `/teachers` and `/my-courses` request redirects to the login page.

Access is checked in three places: URL rules in `SecurityConfig`, annotations with `@PreAuthorize` on the methods of
`TeacherController` and `MyCoursesController`, and hiding the buttons and the windows in the templates
(`sec:authorize`).

## Access by role

| Action                    | OWNER    | ADMIN    | STAFF    | TEACHER  | STUDENT  |
|---------------------------|----------|----------|----------|----------|----------|
| List of teachers          | Yes      | Yes      | Yes      | Yes      | Yes      |
| Teacher page with courses | Yes      | Yes      | Yes      | Yes      | Yes      |
| Create a teacher          | Yes      | Yes      | Yes      | No (403) | No (403) |
| Edit a teacher            | Yes      | Yes      | No (403) | No (403) | No (403) |
| Delete a teacher          | Yes      | Yes      | No (403) | No (403) | No (403) |
| My courses                | No (403) | No (403) | No (403) | Yes      | No (403) |

A user with several roles gets the rights of all of them (SPEC section 2): for example, STAFF + TEACHER opens
My courses.

## Edge cases and their tests

| Case                                               | Expected                                     |
|----------------------------------------------------|----------------------------------------------|
| No teachers                                        | message "There are no teachers yet"          |
| Teacher without lessons (teacher page, My courses) | "No courses yet" / "You have no courses yet" |
| Several lessons of one subject                     | the subject is shown once                    |
| Lessons of another teacher                         | their subjects are not shown in My courses   |
| Only cancelled lessons of a subject                | the subject is shown                         |
| TEACHER account without a teacher profile          | message on My courses, not 500               |
| Create with a taken email (other case of letters)  | error near the email                         |
| Create or edit without a department                | error near the department                    |
| Create with a department that does not exist       | 404, neither account nor teacher is saved    |
| Edit keeps its own email                           | saved, not a duplicate                       |
| Delete a teacher with lessons                      | not deleted, message on the list page        |
| Delete a teacher with other roles                  | not deleted, message on the list page        |
| Delete a teacher without lessons                   | profile and account deleted                  |
| Teacher id that does not exist                     | 404                                          |

## Not part of this feature

* Assigning or reassigning a teacher to a course: there is no link "subject - teacher" (SPEC 3.2); it is done by
  creating and changing lessons (US-22, US-27), a separate feature.
* The schedule of a teacher on the page of a teacher (US-19): not implemented, out of scope (SPEC section 6).
* Sending the one-time password by email (rule 15, US-51): there is no mail in the project yet.
* Deactivating and activating teachers (US-46, US-47, US-49): it belongs to user management.
* Adding and removing the role TEACHER in the admin panel (US-41, US-42, US-43).
* Other interface languages: out of scope, all texts stay in `messages.properties`.

---

# Feature: schedule (Lessons and My schedule)

Source stories: US-9, US-13, US-14, US-15, US-16, US-18, US-20, US-21, US-22, US-25, US-26, US-27, US-28, US-30,
US-31, US-44, US-76, US-77, US-78; rules 1, 2, 3, 6, 7, 11, 14.
A lesson links a date and a pair (`TimeSlot`), a subject, a teacher, a room and one or more groups (SPEC section 3.1).
There is no "schedule" entity: a schedule is the list of lessons of a group or a teacher for a period.
A lesson is never deleted: "delete" in the lesson management is "cancel" (SPEC section 3.2, rule 6).

Every schedule page has the filter "Period": a date field and the list "Day" / "Month", sent as query parameters
(`?date=2026-12-01&view=day`). By default the date is today and the period is "Day". "Today" is the day in the time zone
of the browser of the user: `timezone.js` saves the zone in the cookie `timezone`, and `BrowserTimeZoneLocaleResolver`
puts it to the request (`CurrentDate`); without the cookie the zone of the server is used. The service turns them into the
first and the last day of the period: "Day" is the chosen date only, "Month" is from the first to the last day of the
calendar month of the chosen date (both days included). The lessons are shown in a table grouped by days, sorted by
date and pair number; the month shows only the days that have lessons, there is no calendar grid.

## Features to implement

### F1. List of lessons (US-77, US-13, US-14)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user can open `/lessons` and see all lessons of the chosen period with the date, the pair and its time, the
  subject, the type, the teacher, the room, the groups ("FIT-107, FIT-108") and the status;
* a cancelled lesson is shown with the mark "Cancelled", it is not hidden;
* a period without lessons shows "No lessons for this period".

The forms of creating, editing and cancelling are modal windows on the list page, as for subjects, groups, students and
teachers.

### F2. Create a lesson (US-22, US-31, US-44)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees the button "Create", and it opens a modal window with the subject, the teacher, the room, the pair, the
  date, the type (lecture, practice, lab) and the groups (one or more);
* only active teachers are offered (rule 11), and `LessonService` refuses a deactivated teacher too (error near the
  teacher field); when a lesson is edited, its own teacher stays even if deactivated; all subjects, rooms, pairs and
  groups ("FIT-107") are offered;
* the lesson is saved with `cancelled = false` and appears in the schedules of the teacher and the groups;
* if a field is empty or no group is chosen, the list page is shown again with the window open and the error near the
  field; nothing is saved and the typed values stay;
* STAFF cannot create a lesson with a past date (a date before today): error near the date. ADMIN and OWNER can.

### F3. Conflicts (US-25, US-26; rules 1, 2, 3, 6)
Given a user is logged in with the role STAFF, ADMIN or OWNER and saves a lesson (create or edit)
* if on this date and pair the teacher, the room or one of the groups already has another lesson that is not
  cancelled, nothing is saved, the window stays open with the typed values, and the message says what is busy and which
  lesson it is (date, pair, subject, groups);
* a cancelled lesson does not count, so its pair is free;
* when a lesson is edited, the lesson itself is not counted as a conflict.

The check lives in `LessonService`, in the same transaction as the saving: it is a rule of the domain, so every way of
saving a lesson goes through it. The unique indexes of the database (teacher and room per date and pair) stay as the
last protection; a group has no such index, so for a group only the service checks it.

### F4. Edit a lesson (US-27, US-30, US-44)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees an icon button (a pencil, tooltip "Edit") in the row of a lesson that is not cancelled, and it opens the
  same window filled with the data of the lesson;
* the same validation as in F2 and the conflict checks of F3 are used; a lesson that does not exist gives 404;
* a cancelled lesson has no pencil; a direct request to change it shows a message on the list page.

Given a user is logged in with the role STAFF
* a past lesson has no pencil, a direct request to change it shows a message on the list page, and a lesson cannot be
  moved to a past date (error near the date). ADMIN and OWNER can change past lessons.

### F5. Cancel a lesson (US-28, US-30, US-44)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees an icon button (tooltip "Cancel lesson") in the row of a lesson that is not cancelled; it opens a
  confirmation window with the date, the pair and the subject, and the lesson is cancelled with a POST request;
* the lesson gets `cancelled = true`, stays in the list with the mark "Cancelled", and its pair is free for new lessons;
* cancelling a lesson that is already cancelled changes nothing; a lesson that does not exist gives 404.

Given a user is logged in with the role STAFF
* a past lesson has no cancel button, and a direct request shows a message on the list page. ADMIN and OWNER can cancel
  past lessons.

### F6. My schedule (US-15, US-16, US-18, US-76, US-13, US-14)
Given a user is logged in with the role STUDENT
* the user sees the menu item "My schedule" and can open `/my-schedule`;
* the page shows the lessons of the user's group for the chosen period, with the pair and its time, the subject, the
  type, the teacher, the room and the groups; the group is found by the account of the user (`Student.group`);
* a student without a group sees "You are not in a group yet. Contact the dean's office".

Given a user is logged in with the role TEACHER
* the user sees the menu item "My schedule" and can open `/my-schedule`;
* the page shows the lessons where the user is the teacher for the chosen period, with the pair and its time, the
  subject, the type, the room and the groups; the teacher is found by the account of the user (`Teacher.user`);
* an account with the role TEACHER without a teacher profile sees "Your account is not linked to a teacher profile.
  Contact the dean's office", and the page does not fail.

Given a user is logged in with the role STUDENT or TEACHER
* cancelled lessons are shown with the mark "Cancelled";
* a period without lessons shows "No lessons for this period";
* a date that is not a date (`?date=abc`) or a period that is not "day" or "month" gives 400.

Given a user is logged in without the roles STUDENT and TEACHER (OWNER, ADMIN, STAFF)
* the user does not see the menu item "My schedule", and `/my-schedule` gets 403 and the page "Access denied".

### F7. Access by role (US-8, US-9)
Given a user is logged in with the role TEACHER or STUDENT
* the user does not see the menu item "Lessons", and every `/lessons` request gets 403 and the page "Access denied".

Given a user is not logged in
* every `/lessons` and `/my-schedule` request redirects to the login page.

Access is checked in three places: URL rules in `SecurityConfig`, annotations with `@PreAuthorize` on the methods of
`LessonController` and `MyScheduleController`, and hiding the buttons and the windows in the templates
(`sec:authorize`).

### F8. Sample data
* the data generator creates the lessons of `sample-data.json` in every week from two weeks before the current week to
  four weeks after it, so the month view can be checked; a lesson marked as cancelled in the file is cancelled in the
  current week only;
* the lessons of one week do not conflict with each other (teacher, room, group), and a test checks it.

### F9. Restore a cancelled lesson (US-78; rules 1, 2, 3, 6, 7)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees an icon button (tooltip "Restore lesson") in the row of a cancelled lesson; it opens a confirmation
  window with the date, the pair and the subject, and the lesson is restored with a POST request;
* the lesson gets `cancelled = false` and is shown in the schedules as a normal lesson;
* the conflicts of F3 are checked again, because the pair could be taken while the lesson was cancelled: if the
  teacher, the room or one of the groups is busy, nothing is saved, the list page shows the message that says what is
  busy and which lesson it is;
* restoring a lesson that is not cancelled changes nothing; a lesson that does not exist gives 404.

Given a user is logged in with the role STAFF
* a past lesson has no restore button, and a direct request shows a message on the list page. ADMIN and OWNER can
  restore past lessons.

### F10. Teacher cancels and restores own lessons (US-20, US-21, US-78)
Given a user is logged in with the role TEACHER (and has a teacher profile)
* on `/my-schedule` the user sees the button "Cancel lesson" in the row of own lesson that is not cancelled and is not
  past, and the button "Restore lesson" in the row of own cancelled lesson that is not past; both open a confirmation
  window and work with a POST request;
* cancelling and restoring use the same rules as F5 and F9 (a cancelled lesson stays in the history, the conflicts are
  checked on restoring);
* a teacher cannot cancel or restore a lesson of another teacher: a direct request is refused, nothing changes, and the
  page shows a message;
* a past lesson has no buttons, and a direct request is refused with a message;
* a teacher can change nothing else: the lesson cannot be created, edited or moved.

Given a user is logged in with the role STUDENT
* the user sees no buttons in My schedule; a direct request of cancelling or restoring is refused like a request for a
  lesson of another teacher: the account teaches no lessons, so nothing changes.

A user with the roles TEACHER and STAFF cancels and restores any lesson on `/lessons`, and only own lessons on
`/my-schedule`.

## Access by role

| Action                  | OWNER    | ADMIN    | STAFF                | TEACHER                         | STUDENT  |
|-------------------------|----------|----------|----------------------|---------------------------------|----------|
| List of lessons         | Yes      | Yes      | Yes                  | No (403)                        | No (403) |
| Create a lesson         | Yes      | Yes      | Yes, not in the past | No (403)                        | No (403) |
| Edit a lesson           | Yes      | Yes      | Yes, not in the past | No (403)                        | No (403) |
| Cancel a lesson         | Yes      | Yes      | Yes, not in the past | Only own, not in the past       | No        |
| Restore a lesson        | Yes      | Yes      | Yes, not in the past | Only own, not in the past       | No        |
| My schedule             | No (403) | No (403) | No (403)             | Yes                             | Yes      |

A user with several roles gets the rights of all of them (SPEC section 2): for example, STAFF + TEACHER opens both
pages. An account with STUDENT and TEACHER sees the schedule of the teacher on My schedule (SPEC section 3.2).

## Edge cases and their tests

| Case                                                    | Expected                                      |
|---------------------------------------------------------|-----------------------------------------------|
| Lesson on the first or the last day of the period       | shown                                         |
| Lesson on the day before or the day after the period    | not shown                                     |
| "Month" for 31 December, February of a leap year        | from the 1st to 31 December / to 29 February  |
| No parameters                                           | today, "Day"                                  |
| `?date=abc` or `?view=week`                             | 400                                           |
| Lesson of another group / another teacher               | not in My schedule                            |
| Lesson for two groups                                   | shown to both groups, with both group names   |
| Cancelled lesson                                        | shown with the mark "Cancelled"               |
| No lessons in the period                                | "No lessons for this period"                  |
| Student without a group                                 | "You are not in a group yet..."               |
| TEACHER account without a teacher profile               | message on My schedule, not 500               |
| Teacher, room or group busy on this date and pair       | not saved, message about the conflict         |
| The busy lesson is cancelled                            | saved                                         |
| Edit a lesson without changing the date and pair        | saved, not a conflict with itself             |
| STAFF creates or moves a lesson to a past date          | error near the date                           |
| STAFF changes or cancels a past lesson                  | not changed, message on the list page         |
| ADMIN or OWNER changes or cancels a past lesson         | saved                                         |
| Today's lesson whose time is gone                       | not past: STAFF can change it                 |
| Edit a cancelled lesson                                 | not changed, message on the list page         |
| Cancel a cancelled lesson                               | nothing changes                               |
| Restore a cancelled lesson, its pair is still free      | `cancelled = false`                           |
| Restore a lesson, teacher, room or group is busy now    | not restored, message about the conflict      |
| Restore a lesson that is not cancelled                  | nothing changes                               |
| STAFF restores a past lesson                            | not restored, message on the list page        |
| ADMIN or OWNER restores a past lesson                   | restored                                      |
| Teacher cancels or restores own lesson                  | saved                                         |
| Teacher cancels or restores a lesson of another teacher | refused, message, nothing changes             |
| Teacher cancels or restores a past lesson               | refused, message, nothing changes             |
| TEACHER account without a teacher profile               | cannot cancel or restore anything             |
| Student sends cancel or restore                         | refused as not own lesson, nothing changes    |
| No group chosen in the form                             | error near the groups                         |
| Lesson, subject, teacher, room, pair or group not found | 404                                           |

## Not part of this feature

* The schedule of another group for a student, and the schedule of any group, teacher or room for TEACHER and STAFF
  (US-17, US-19): not implemented, out of scope (SPEC section 6). My schedule has no group filter.
* Series of repeated lessons and cancelling a series (US-23, US-24, US-29): not implemented, out of scope (SPEC
  section 6).
* The warning "The room has fewer seats than students" (US-32): not implemented, out of scope (SPEC section 6).
* A calendar grid for the month and links to the previous and the next period.
* Deleting lessons: a lesson is only cancelled (SPEC section 3.2).
* Other interface languages: out of scope, all texts stay in `messages.properties`.

---

# Feature: anonymous access (Public courses)

In this project a "course" is a `Subject` (SPEC section 3.2). Source stories: US-5, US-79, US-80.

## Features to implement

### F0. Public home page (US-80)
Given an anonymous user D
* D can open `/` and see a welcome page: the name of the application, a short description, the buttons "Log in" and
  "Create an account", and a link to `/courses`;
* the page has no data from the database.

Given a logged-in user with any role
* `/` shows the home page for their roles, as before.


### F1. Public list of courses (US-79)
Given an anonymous user D
* D can open `/courses` and see all courses with code, name and department, sorted by name;
* D does not see the schedule, teachers, groups or students, links to their pages, or any buttons "Create", "Edit"
  and "Delete";
* the page shows "There are no courses yet" when there are no subjects.

The page is a separate view of the data: it has its own controller, its own template and its own DTO with only
`code`, `name` and the name of the department. It is not the page `/subjects` with hidden columns.

### F2. Menu and login page
Given an anonymous user D
* the public home page has a link "Courses" to `/courses`;
* the navbar shows nothing else except the login link.

### F3. The rest of the application stays closed (US-5)
Given an anonymous user D
* every other request (`/subjects`, `/groups`, `/teachers`, `/lessons`, `/my-schedule`, `/admin/**`, ...)
  redirects to the login page;
* a POST request to any path gets the login page or 403 and changes nothing.

Given a logged-in user with any role
* `/courses` redirects to `/subjects`.

Access is checked in two places: the URL rule in `SecurityConfig` (`GET /` and `GET /courses` are `permitAll`, everything else stays as
it was), and the data of the page: the service method returns the DTO with the three fields only.

## Access by page

| Page                   | Anonymous | STUDENT / TEACHER | STAFF / ADMIN / OWNER |
|------------------------|-----------|-------------------|-----------------------|
| `/`                    | Yes (welcome page) | Yes (home) | Yes (home)         |
| `/courses`             | Yes       | redirect `/subjects` | redirect `/subjects` |
| `/subjects`            | login     | Yes               | Yes                   |
| `/groups`, `/teachers` | login     | Yes               | Yes                   |
| `/lessons`, `/admin/**`, `/my-*` | login | by role (as before) | by role (as before) |

## Edge cases and expected behavior

| Situation                                      | Result                                     |
|------------------------------------------------|--------------------------------------------|
| Anonymous opens `/courses`                     | the list, 200                              |
| No subjects                                    | "There are no courses yet"                 |
| Anonymous opens `/subjects`                    | redirect to the login page                 |
| Anonymous sends POST to `/subjects` or `/courses` | no access, nothing changes              |
| Response of `/courses` contains a teacher, a group, a student or a lesson | never (checked by a test) |
| Logged-in user opens `/courses`                | redirect to `/subjects`                    |
| Rules of 4.4-4.9 for every role                | do not change; their tests stay green      |

## Not part of this feature

* Registration, login, password change (US-1...US-12): they are separate features.
* A public schedule, public teachers or groups: SPEC does not allow them.
* Other interface languages: out of scope, all texts stay in `messages.properties`.

---

# Feature: registration and passwords (Register, Change password)

Source stories: US-1, US-2, US-4, US-10, US-11, US-12; rules 5, 9, 15.
The sending of one-time passwords by email (US-51) and the creation of such passwords by ADMIN are not part of this
feature: the service already creates a user with `passwordChangeRequired = true` (US-33, US-64).

## Features to implement

### F1. Student registration (US-1, US-2)
Given an anonymous user D
* D can open `/register` and fill in the first name, the last name, the email, the password and the repeated password;
* the account gets the role STUDENT and a student profile without a group; `passwordChangeRequired` is `false`;
* D is redirected to the login page with the message "Your account has been created. Log in."; after the login the home
  page shows "You are not in a group yet" (US-16, US-69);
* the first name, the last name and the email are required, the names and the email are not longer than the columns
  (100, 100, 255), the email has a valid format and is not taken (compared without case);
* the password follows rule 9: 8 to 72 characters (72 is the limit of BCrypt), at least one letter, at least one
  digit; the repeated password must be the same;
* with an error the page is shown again with the error near the field; nothing is saved, the typed values stay except
  the passwords.

Given a logged-in user
* `/register` redirects to the home page.

### F2. Change own password (US-10)
Given a logged-in user with any role
* the user can open `/password` (a link in the navbar) and enter the current password, the new password and the
  repeated new password;
* the current password must be correct; the new password follows rule 9 and differs from the current one;
* the password is saved as a BCrypt hash, `passwordChangeRequired` becomes `false`, and the other sessions of the user
  (other devices) end, the current session stays;
* the user is redirected to the home page with the message "The password has been changed."

### F3. One-time password (US-11, US-12)
Given a user with `passwordChangeRequired = true` who has logged in
* every page except `/password`, `/logout` and the static files redirects to `/password`, which shows the message that
  the user must set their own password;
* the user can log out; the one-time password stays valid until the user has set their own (rule 15);
* after the change the user works as usual.

Given a user who has already set their own password
* the one-time password does not work: the login shows "Wrong email or password" (US-12; this is already true, because
  the old hash is replaced).

## Access by page

| Page                 | Anonymous       | Logged in, password is set | Logged in, one-time password |
|----------------------|-----------------|----------------------------|------------------------------|
| `/register`          | Yes             | redirect `/`               | redirect `/password`         |
| `/password`          | login           | Yes                        | Yes                          |
| every other page     | as before       | as before                  | redirect `/password`         |

## Edge cases and expected behavior

| Situation                                              | Result                                          |
|--------------------------------------------------------|-------------------------------------------------|
| Registration with an email in other case               | error "A user with this email already exists"   |
| Registration, password shorter than 8                  | error near the password                         |
| Registration, password without a digit or a letter     | error near the password                         |
| Registration, repeated password is different           | error near the repeated password                |
| Registration, empty or too long name or email          | error near the field                            |
| Change password, wrong current password                | error near the current password, nothing saved  |
| Change password, new password equals the current one   | error near the new password, nothing saved      |
| Change password, weak new password                     | error near the new password                     |
| Change password on one device                          | other devices are sent to the login page        |
| Anonymous opens `/password`                            | redirect to the login page                      |
| One-time user opens `/subjects`                        | redirect to `/password`                         |
| One-time user sends POST to another page               | redirect to `/password`, nothing changes        |

## Not part of this feature

* Password recovery by email (SPEC section 6) and the reset of a password by ADMIN (US-51).
* Sending the one-time password by email.
* Automatic login after the registration.
* Other interface languages: out of scope, all texts stay in `messages.properties`.

---

# Feature: user management (Admin users)

Source stories: US-40, US-45, US-46, US-47, US-49, US-50, US-51, US-54, US-55, US-56; rules 5, 15.
Adding and removing the roles STAFF and ADMIN (US-40) already works on `/admin/users`; this feature adds the rest of
the admin panel. ADMIN and OWNER open it, other roles get 403.

## Features to implement

### F1. Create STAFF and ADMIN (US-45)
Given a user with the role ADMIN or OWNER
* the button "Create user" opens `/admin/users/new` with the first name, the last name, the email and the role (STAFF or
  ADMIN);
* the account is created with a generated one-time password (`passwordChangeRequired = true`); the password is not
  shown to anybody;
* the first name, the last name and the email follow the same rules as in the registration (required, 100, 100, 255,
  valid email, not taken compared without case);
* with an error the page is shown again with the error near the field; with success the list shows "The account is
  created and a one-time password is generated."

### F2. Edit the data of a user (US-50, US-55)
Given ADMIN or OWNER
* the button "Edit" opens `/admin/users/{id}/edit` with the first name, the last name and the email of the user;
* the same checks as in F1; the own email of the user is not counted as taken;
* the data of the OWNER cannot be changed by anybody: no button, and a direct request is refused with a message.

### F3. Deactivate and activate (US-46, US-47, US-49, US-54, US-55, US-56)
Given ADMIN or OWNER
* "Deactivate" sets `active = false`; the user cannot log in any more, and the sessions that are open end at once; the
  lessons and the profile stay;
* "Activate" sets `active = true` again;
* the refusals are shown on the list as a message: nobody deactivates themselves; the OWNER cannot be deactivated; a
  user who is a teacher with lessons from today on (not cancelled) cannot be deactivated until the lessons are given to
  another teacher.

### F4. Reset a password (US-51)
Given ADMIN or OWNER
* "Reset password" asks for a confirmation, then saves a new random one-time password hash, sets
  `passwordChangeRequired = true` and ends the open sessions of the user; the old password stops working;
* ADMIN does not see the new password;
* nobody resets their own password here (they use "Change password"), and the password of the OWNER is not reset.

## Access by page

| Action                                      | ADMIN, OWNER | STAFF, TEACHER, STUDENT | Anonymous |
|---------------------------------------------|--------------|-------------------------|-----------|
| `/admin/users` list, create, edit           | Yes          | 403                     | login     |
| deactivate, activate, reset password (POST) | Yes          | 403                     | login     |

## Edge cases and expected behavior

| Situation                                          | Result                                             |
|----------------------------------------------------|----------------------------------------------------|
| Create with an email in other case that is taken   | error "A user with this email already exists"      |
| Create with the role OWNER, TEACHER or STUDENT     | refused (not assignable in the admin panel)        |
| Edit: change the email to the email of another user | error near the email, nothing saved               |
| Edit or deactivate the OWNER                       | refused with a message                             |
| Deactivate yourself                                | refused with a message                             |
| Deactivate a teacher with a future lesson          | refused with a message                             |
| Reset the password of yourself or of the OWNER     | refused with a message                             |
| POST without the CSRF token                        | 403                                                |
| Deactivated user has an open session               | the session ends, the next request goes to login   |

## Not part of this feature

* Sending the one-time password by email: there is no mail dependency and no mail server yet, so a created or reset
  user cannot get the password until the sending is added (US-45, US-51 are done without the email part).
* Other interface languages: out of scope, all texts stay in `messages.properties`.
* Deleting users in the admin panel (students and teachers are deleted on their own pages, US-68, US-74).

---

# Feature: error pages and error handling (403, 404, 500)

Source stories: US-9 (403); SPEC section 5 (server-side validation, errors in the layout).

## Features to implement

### F1. Pages of errors in the layout
Given a user opens a page that ends with an error
* status 403: the page "Access denied" (exists);
* status 404 (unknown record or address): the page "Page not found" with a button to the home page;
* status 500 (unexpected error): the page "Something went wrong" with a button to the home page; it does not show the
  text of the exception or the stack trace, they stay in the log of the server;
* other client errors (400, 405, a wrong value of a parameter such as `?view=abc` or `?date=abc`): the page "The
  request cannot be processed" with the number of the status;
* every page has the navbar and the footer of the layout; the menu is shown to a logged-in user only.

### F2. One handler for a missing record
* `GlobalExceptionHandler` turns `EntityNotFoundException` of every controller into the status 404, so the page of F1
  is shown (before, six controllers had the same handler);
* `/error` is open for everybody, so an anonymous user also sees the page of an error and not the login page.

### F3. Validation of forms (review)
* every form with `@Valid` has a `BindingResult`: an error is shown near the field and nothing is saved;
* a form error that only the database can find (an email or a group name that is taken) is shown near the field too;
* a wrong filter value does not give 500: `?page=-1` is shown as the first page, `?group=abc` gives 404.
* the typed values stay in the form after an error, also the date of a lesson (it is sent to the page in the ISO format,
  because the field of the type `date` does not accept the format of the language of the browser).

## Edge cases and expected behavior

| Situation                                       | Result                                           |
|-------------------------------------------------|--------------------------------------------------|
| Logged-in user opens `/groups/999999`           | page "Page not found"                            |
| Logged-in user opens an address that is unknown | page "Page not found"                            |
| Anonymous user opens an address that is unknown | redirect to the login page (the rule of US-5)    |
| `/lessons?view=abc`                             | page "The request cannot be processed", 400      |
| An unexpected error in a service                | page "Something went wrong", no details          |
| Anonymous user, an unexpected error on `/courses` | page "Something went wrong"                    |
| POST without the CSRF token                     | 403 page                                         |

## Not part of this feature

* Ukrainian texts: out of scope (SPEC section 6).
* A custom page for the statuses 5xx other than 500.
* Sending the errors to a monitoring system.

---

# Feature: check of all roles together (integration tests)

Source stories: US-5, US-8, US-9, US-10, US-46, US-47, US-49, US-51, US-55, US-56; the roles of SPEC section 2.

## Features to implement

### F1. Ended sessions go to the login page
* when the session of a user is ended (the user was deactivated, the password was reset, or the password was changed on
  another device), the next request goes to `/login?expired`, which shows "Your session has ended. Log in again.";
* before, the user got a plain text answer of Spring Security.

### F2. Tests of the whole application (no mocks, real PostgreSQL, real login with the form)
* `RoleAccessIntegrationTest`: every role (anonymous, STUDENT, TEACHER, STAFF, ADMIN, OWNER) opens every page with real
  data, and the status is the one of the access table (200, 403 or redirect to login); the menu of every role has
  only its links; the pages of a group, a teacher, the schedule and the lessons show the records; a missing record
  gives 404;
* `AccountFlowsIntegrationTest`: registration and the first login, creating STAFF with a one-time password and the
  forced change of it, ending of the other sessions, deactivation and activation, the protection of the OWNER and of
  the own account, a teacher with a future lesson, the reset of a password, and the lesson that STAFF creates, the
  student and the teacher see and the teacher cancels (a teacher cannot cancel a lesson of another teacher).

## Not part of this feature

* A check in a real browser: the tests use MockMvc, so JavaScript (modal windows, the time zone cookie) is not run.
* Sending the one-time password by email: the test sets a known password in place of the email.


