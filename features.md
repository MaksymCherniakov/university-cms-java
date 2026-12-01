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
* Ukrainian texts (US-6): new texts go to `messages.properties`, translation is a separate task.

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
* The schedule of a group (US-17, US-19): it belongs to the schedule feature.
* Ukrainian texts (US-6): new texts go to `messages.properties`, translation is a separate task.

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
* Ukrainian texts (US-6): new texts go to `messages.properties`, translation is a separate task.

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
* The schedule of a teacher (US-18, US-19): it belongs to the schedule feature.
* Sending the one-time password by email (rule 15, US-51): there is no mail in the project yet.
* Deactivating and activating teachers (US-46, US-47, US-49): it belongs to user management.
* Adding and removing the role TEACHER in the admin panel (US-41, US-42, US-43).
* Ukrainian texts (US-6): new texts go to `messages.properties`, translation is a separate task.
