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

Access is checked in three places: URL rules in `SecurityConfig`, `@PreAuthorize` on the methods of `SubjectService`,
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

Access is checked in three places: URL rules in `SecurityConfig`, `@PreAuthorize` on the methods of `GroupService`,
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

## Steps

- [x] 1. features.md and the SPEC update
- [x] 2. List: access for every logged-in user, the menu item for every role, controller tests
- [ ] 3. Group page: students and subjects (one query each), links from the list, 404, tests
- [ ] 4. Create: modal window, validation, duplicate in a faculty, `@PreAuthorize`, tests
- [ ] 5. Edit: the same modal window, tests
- [ ] 6. Add and remove students on the group page, tests
- [ ] 7. Delete: confirmation window, POST, message for a group in use, tests
- [ ] 8. Check in the browser under OWNER, ADMIN, STAFF, TEACHER and STUDENT, merge into `main`
