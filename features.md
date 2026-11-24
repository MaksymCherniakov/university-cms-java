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
