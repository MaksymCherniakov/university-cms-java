package com.university_cms.integration;

import com.university_cms.controller.enums.message.StudentMessage;
import com.university_cms.controller.enums.message.UserMessage;
import com.university_cms.controller.schedule.LessonController;
import com.university_cms.controller.university.GroupController;
import com.university_cms.controller.university.StudentController;
import com.university_cms.controller.university.SubjectController;
import com.university_cms.controller.university.TeacherController;
import com.university_cms.model.enums.LessonType;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Subject;
import com.university_cms.model.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The server checks the data itself, also when the request does not come from the form of the page: every test sends
 * a request that the page would not allow (a value that the lists and the attributes of the form hide, such as a
 * deactivated teacher, a wrong type, a too long text) and checks that the server refuses it and saves nothing.
 * <p>
 * The errors that only a unique constraint of the database can find (a taken email, a taken name of a group) are not
 * here: the test runs in one transaction, and an error of the database breaks it. They are checked by the tests of
 * the services on the database (for example StudentServiceDatabaseTest).
 */
class BackendValidationIntegrationTest extends IntegrationTestBase {

    private static final String TOO_LONG_NAME = "x".repeat(101);

    @Test
    void createLesson_shouldShowErrorNearTeacherAndSaveNothing_whenTeacherIsDeactivated() throws Exception {

        otherTeacherUser.setActive(false);
        entityManager.flush();
        long lessonsBefore = count(Lesson.class);

        mockMvc.perform(lessonRequest("/lessons", Map.of("teacherId", otherTeacher.getId().toString())))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode(LessonController.FORM_ATTRIBUTE, "teacherId",
                        LessonController.TEACHER_INACTIVE_ERROR_CODE));

        assertThat(count(Lesson.class)).isEqualTo(lessonsBefore);

    }

    @Test
    void updateLesson_shouldShowErrorNearTeacherAndChangeNothing_whenNewTeacherIsDeactivated() throws Exception {

        otherTeacherUser.setActive(false);
        entityManager.flush();

        mockMvc.perform(lessonRequest("/lessons/" + futureLesson.getId(),
                        Map.of("teacherId", otherTeacher.getId().toString(),
                                "date", futureLesson.getDate().toString(),
                                "timeSlotId", firstPair.getId().toString())))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode(LessonController.FORM_ATTRIBUTE, "teacherId",
                        LessonController.TEACHER_INACTIVE_ERROR_CODE));

        assertThat(futureLesson.getTeacher()).isEqualTo(teacher);

    }

    @Test
    void createLesson_shouldShowErrorNearDateAndSaveNothing_whenStaffUsesPastDate() throws Exception {

        long lessonsBefore = count(Lesson.class);

        mockMvc.perform(lessonRequest("/lessons", Map.of("date", LocalDate.now().minusDays(1).toString())))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode(LessonController.FORM_ATTRIBUTE, "date",
                        LessonController.DATE_PAST_ERROR_CODE));

        assertThat(count(Lesson.class)).isEqualTo(lessonsBefore);

    }

    @ParameterizedTest
    @CsvSource({
            "groupIds,   ''",
            "type,       NOT_A_TYPE",
            "date,       not-a-date",
            "timeSlotId, ''"
    })
    void createLesson_shouldShowErrorNearFieldAndSaveNothing_whenFieldIsWrong(String field, String value)
            throws Exception {

        long lessonsBefore = count(Lesson.class);
        Map<String, String> changes = new HashMap<>();
        changes.put(field, value.isEmpty() ? null : value);

        mockMvc.perform(lessonRequest("/lessons", changes))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(LessonController.FORM_ATTRIBUTE, field));

        assertThat(count(Lesson.class)).isEqualTo(lessonsBefore);

    }

    @Test
    void createLesson_shouldReturnNotFound_whenSubjectDoesNotExist() throws Exception {

        mockMvc.perform(lessonRequest("/lessons", Map.of("subjectId", String.valueOf(Long.MAX_VALUE))))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @CsvSource({
            "firstName, 101 letters",
            "lastName,  101 letters",
            "email,     not-an-email",
            "email,     ''",
            "firstName, ' '"
    })
    void createStudent_shouldShowErrorNearFieldAndSaveNothing_whenFieldIsWrong(String field, String value)
            throws Exception {

        long usersBefore = count(User.class);

        mockMvc.perform(formRequest("/students", staffUser, Map.of(
                        "firstName", "Mykola", "lastName", "Sydorenko", "email", "mykola@integration.example"),
                        field, value.equals("101 letters") ? TOO_LONG_NAME : value))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(StudentController.FORM_ATTRIBUTE, field));

        assertThat(count(User.class)).isEqualTo(usersBefore);

    }

    @Test
    void createTeacher_shouldShowErrorNearDepartmentAndSaveNothing_whenDepartmentIsNotChosen() throws Exception {

        long usersBefore = count(User.class);

        mockMvc.perform(formRequest("/teachers", staffUser, Map.of(
                        "firstName", "Petro", "lastName", "Lysenko", "email", "petro@integration.example"),
                        "departmentId", ""))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(TeacherController.FORM_ATTRIBUTE, "departmentId"));

        assertThat(count(User.class)).isEqualTo(usersBefore);

    }

    @Test
    void createTeacher_shouldReturnNotFoundAndSaveNothing_whenDepartmentDoesNotExist() throws Exception {

        long usersBefore = count(User.class);

        mockMvc.perform(formRequest("/teachers", staffUser, Map.of(
                        "firstName", "Petro", "lastName", "Lysenko", "email", "petro@integration.example"),
                        "departmentId", String.valueOf(Long.MAX_VALUE)))
                .andExpect(status().isNotFound());

        assertThat(count(User.class)).isEqualTo(usersBefore);

    }

    @ParameterizedTest
    @CsvSource({"999", "12", "1234", "abc", "007"})
    void createGroup_shouldShowErrorNearName_whenNameIsNotThreeDigitsWithYearFromOneToSix(String name)
            throws Exception {

        long groupsBefore = count(Group.class);

        mockMvc.perform(formRequest("/groups", staffUser, Map.of("facultyId", faculty.getId().toString()),
                        "name", name))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(GroupController.FORM_ATTRIBUTE, "name"));

        assertThat(count(Group.class)).isEqualTo(groupsBefore);

    }

    @ParameterizedTest
    @CsvSource({
            "name,         ''",
            "code,         ''",
            "departmentId, ''"
    })
    void createSubject_shouldShowErrorNearFieldAndSaveNothing_whenFieldIsEmpty(String field, String value)
            throws Exception {

        long subjectsBefore = count(Subject.class);

        mockMvc.perform(formRequest("/subjects", staffUser, Map.of(
                        "name", "Operating systems", "code", "OS-101",
                        "departmentId", department.getId().toString()), field, value))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE, field));

        assertThat(count(Subject.class)).isEqualTo(subjectsBefore);

    }

    @Test
    void assignGroup_shouldRefuseWithMessage_whenStudentIsDeactivated() throws Exception {

        studentUser.setActive(false);
        entityManager.flush();

        mockMvc.perform(formRequest("/students/" + student.getId() + "/group", staffUser, Map.of(),
                        "groupId", group.getId().toString()))
                .andExpect(flash().attribute("errorMessageKey", StudentMessage.INACTIVE.getKey()));

    }

    @Test
    void addStudentToGroup_shouldShowErrorNearStudent_whenStudentIsDeactivated() throws Exception {

        studentUser.setActive(false);
        entityManager.flush();

        mockMvc.perform(formRequest("/groups/" + group.getId() + "/students", staffUser, Map.of(),
                        "studentId", student.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode(GroupController.STUDENT_FORM_ATTRIBUTE, "studentId",
                        GroupController.STUDENT_INACTIVE_ERROR_CODE));

    }

    @ParameterizedTest
    @CsvSource({"TEACHER", "STUDENT", "OWNER"})
    void createUser_shouldRefuseWithMessageAndSaveNothing_whenRoleIsNotStaffOrAdmin(String role) throws Exception {

        long usersBefore = count(User.class);

        mockMvc.perform(formRequest("/admin/users/new", adminUser, Map.of(
                        "firstName", "Nina", "lastName", "Newuser", "email", "nina@integration.example"),
                        "role", role))
                .andExpect(flash().attribute("errorMessageKey", UserMessage.ROLE_NOT_ASSIGNABLE.getKey()));

        assertThat(count(User.class)).isEqualTo(usersBefore);

    }

    @Test
    void createUser_shouldShowErrorNearRole_whenRoleIsNotKnown() throws Exception {

        mockMvc.perform(formRequest("/admin/users/new", adminUser, Map.of(
                        "firstName", "Nina", "lastName", "Newuser", "email", "nina@integration.example"),
                        "role", "SUPERUSER"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "role"));

    }

    @ParameterizedTest
    @CsvSource({
            "email,     not-an-email",
            "firstName, ''"
    })
    void editUser_shouldShowErrorNearFieldAndChangeNothing_whenFieldIsWrong(String field, String value)
            throws Exception {

        String emailBefore = studentUser.getEmail();

        mockMvc.perform(formRequest("/admin/users/" + studentUser.getId() + "/edit", adminUser, Map.of(
                        "firstName", "Stella", "lastName", "Student", "email", "stella@integration.example"),
                        field, value))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", field));

        assertThat(studentUser.getEmail()).isEqualTo(emailBefore);

    }

    @ParameterizedTest
    @CsvSource({"short1", "onlyletters", "12345678"})
    void changePassword_shouldShowErrorNearNewPasswordAndKeepOldOne_whenNewPasswordIsWeak(String newPassword)
            throws Exception {

        String hashBefore = studentUser.getPasswordHash();

        mockMvc.perform(formRequest("/password", studentUser, Map.of("currentPassword", PASSWORD),
                        "newPassword", newPassword, "newPasswordRepeat", newPassword))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "newPassword"));

        assertThat(studentUser.getPasswordHash()).isEqualTo(hashBefore);

    }

    @Test
    void createStudent_shouldBeRefusedWithForbidden_whenUserIsStudent() throws Exception {

        long usersBefore = count(User.class);

        mockMvc.perform(formRequest("/students", studentUser, Map.of(
                        "firstName", "Mykola", "lastName", "Sydorenko", "email", "mykola@integration.example")))
                .andExpect(status().isForbidden());

        assertThat(count(User.class)).isEqualTo(usersBefore);

    }

    @Test
    void createUser_shouldBeRefusedWithForbidden_whenRoleIsNotAdmin() throws Exception {

        for (User user : new User[]{studentUser, teacherUser, staffUser}) {
            mockMvc.perform(formRequest("/admin/users/new", user, Map.of(
                            "firstName", "Nina", "lastName", "Newuser", "email", "nina@integration.example",
                            "role", RoleName.STAFF.name())))
                    .andExpect(status().isForbidden());
        }

    }

    private MockHttpServletRequestBuilder lessonRequest(String url, Map<String, String> changes) throws Exception {

        Map<String, String> fields = new HashMap<>(Map.of(
                "subjectId", subject.getId().toString(),
                "teacherId", teacher.getId().toString(),
                "roomId", room.getId().toString(),
                "timeSlotId", secondPair.getId().toString(),
                "date", futureLesson.getDate().plusDays(1).toString(),
                "type", LessonType.PRACTICE.name(),
                "groupIds", group.getId().toString()));

        for (Map.Entry<String, String> change : changes.entrySet()) {
            if (change.getValue() == null) {
                fields.remove(change.getKey());
            } else {
                fields.put(change.getKey(), change.getValue());
            }
        }

        return formRequest(url, staffUser, fields);

    }

    private MockHttpServletRequestBuilder formRequest(String url, User user, Map<String, String> fields,
                                                      String... changedField) throws Exception {

        MockHttpServletRequestBuilder request = post(url).with(csrf()).session(login(user));

        Map<String, String> all = new HashMap<>(fields);

        if (changedField.length == 2) {
            all.put(changedField[0], changedField[1]);
        } else if (changedField.length == 4) {
            all.put(changedField[0], changedField[1]);
            all.put(changedField[2], changedField[3]);
        }

        all.forEach(request::param);

        return request;

    }

    private long count(Class<?> type) {
        return entityManager.createQuery("select count(entity) from " + type.getName() + " entity", Long.class)
                .getSingleResult();
    }

}
