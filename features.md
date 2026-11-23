# Feature: course management (Subjects)

In this project a "course" is a `Subject` (SPEC section 3.2). Source stories: US-9, US-39, US-52, US-53, US-57, US-58.

## Features to implement

### F1. List of subjects (US-57)
Given a user is logged in with any role (ADMIN, OWNER, STAFF, TEACHER, STUDENT)
* the user can open `/subjects` and see all subjects with code, name and department, sorted by name;
* the page shows a message when there are no subjects.

### F2. Create a subject (US-39, US-58)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees the button "Create" and can open the create form;
* the user can save a subject with name, code and department;
* if the name, the code or the department is empty, the form shows an error near the field and nothing is saved.

### F3. Edit a subject (US-39, US-58)
Given a user is logged in with the role STAFF, ADMIN or OWNER
* the user sees the button "Edit" in every row and can change name, code and department;
* the same validation as in F2 is used.

### F4. Delete a subject (US-52, US-53)
Given a user is logged in with the role ADMIN or OWNER
* the user sees the button "Delete" and deletes a subject with a POST request after a confirmation;
* if lessons use the subject, it is not deleted, and the list page shows a message about it.

Given a user is logged in with the role STAFF
* the user does not see the button "Delete", and a direct POST request gets 403.

### F5. Access by role (US-8, US-9)
Given a user is logged in with the role TEACHER or STUDENT
* the user sees the list only: no "Create", "Edit" or "Delete" buttons;
* direct requests to create, change or delete a subject get 403 and the page "Access denied".

Given a user is not logged in
* every `/subjects` request redirects to the login page.

Access is checked in three places: URL rules in `SecurityConfig`, `@PreAuthorize` on the methods of `SubjectService`,
and hiding the buttons in the template.

## Access by role

| Action | OWNER                          | ADMIN                          | STAFF                          | TEACHER                        | STUDENT                        |
|--------|--------------------------------|--------------------------------|--------------------------------|--------------------------------|--------------------------------|
| List   | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    |
| Create | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    | $\color{red}{\text{No (403)}}$ | $\color{red}{\text{No (403)}}$ |
| Edit   | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    | $\color{red}{\text{No (403)}}$ | $\color{red}{\text{No (403)}}$ |
| Delete | $\color{green}{\text{Yes}}$    | $\color{green}{\text{Yes}}$    | $\color{red}{\text{No (403)}}$ | $\color{red}{\text{No (403)}}$ | $\color{red}{\text{No (403)}}$ |

OWNER has the same rights as ADMIN (SPEC section 2). An anonymous user is redirected to the login page for every action.

## Not part of this feature

* Assigning a teacher or groups to a subject. There is no link "subject - teacher" and "subject - group" in the model
  (SPEC 3.2). The teacher and the groups are chosen in a lesson (US-22, US-27), so this is covered by the lessons.
* A unique subject code: the code is not unique.
* Ukrainian texts (US-6): new texts go to `messages.properties`, translation is a separate task.

## Steps (one commit each)

1. features.md and the SPEC update
2. List: access for every logged-in user, controller tests
3. Create: form, validation, `@PreAuthorize`, tests
4. Edit: form, tests
5. Delete: POST with confirmation, message for a used subject, tests
6. Check in the browser under ADMIN, STAFF, TEACHER and STUDENT, merge into `main`
