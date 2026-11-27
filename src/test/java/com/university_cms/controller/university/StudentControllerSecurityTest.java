package com.university_cms.controller.university;

import com.university_cms.dto.form.university.StudentForm;
import com.university_cms.dto.form.university.StudentGroupForm;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.StudentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Checks the annotations of access on the methods of StudentController (method security, the second line of defence
 * after the URL rules). The methods are called directly, so the URL rules of SecurityConfig do not answer instead of
 * the annotations. The controller is a Spring bean with a security proxy; the services are mocks.
 * <p>
 * STAFF, ADMIN and OWNER create students and assign them to groups; only ADMIN and OWNER change the data of a student
 * and delete students. TEACHER and STUDENT do nothing here: they see the students of a group on its page.
 */
@SpringJUnitConfig(classes = {StudentController.class, StudentControllerSecurityTest.MethodSecurityConfig.class})
class StudentControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private final Long studentId = 10L;
    private final Long groupId   = 7L;

    private final String filter = StudentService.ALL_GROUPS;
    private final int    page   = 0;

    private final StudentForm      studentForm = studentForm("Maria", "Melnyk", "maria.melnyk@example.com");
    private final StudentGroupForm groupForm   = groupForm(groupId);

    private final BindingResult      studentBindingResult = new BeanPropertyBindingResult(studentForm, "studentForm");
    private final BindingResult      groupBindingResult   = new BeanPropertyBindingResult(groupForm, "groupForm");
    private final Model              model                = new ExtendedModelMap();
    private final RedirectAttributes redirectAttributes   = new RedirectAttributesModelMap();

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private GroupService groupService;

    @Autowired
    private StudentController studentController;

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> studentController.create(studentForm, studentBindingResult, filter, page, model,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(studentService);

    }

    @Test
    @WithAnonymousUser
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> studentController.create(studentForm, studentBindingResult, filter, page, model,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(studentService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void create_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> studentController.create(studentForm, studentBindingResult, filter, page, model,
                redirectAttributes))
                .doesNotThrowAnyException();

        verify(studentService).create(studentForm);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsNotAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> studentController.update(studentId, studentForm, studentBindingResult, filter, page,
                model, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(studentService);

    }

    @Test
    @WithAnonymousUser
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> studentController.update(studentId, studentForm, studentBindingResult, filter, page,
                model, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(studentService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void update_shouldBeAllowed_whenUserIsAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> studentController.update(studentId, studentForm, studentBindingResult, filter, page,
                model, redirectAttributes))
                .doesNotThrowAnyException();

        verify(studentService).update(studentId, studentForm);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void delete_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsNotAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> studentController.delete(studentId, filter, page, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(studentService);

    }

    @Test
    @WithAnonymousUser
    void delete_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> studentController.delete(studentId, filter, page, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(studentService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void delete_shouldBeAllowed_whenUserIsAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> studentController.delete(studentId, filter, page, redirectAttributes))
                .doesNotThrowAnyException();

        verify(studentService).delete(studentId);

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void assignGroup_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> studentController.assignGroup(studentId, groupForm, groupBindingResult, filter, page,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @Test
    @WithAnonymousUser
    void assignGroup_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> studentController.assignGroup(studentId, groupForm, groupBindingResult, filter, page,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void assignGroup_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> studentController.assignGroup(studentId, groupForm, groupBindingResult, filter, page,
                redirectAttributes))
                .doesNotThrowAnyException();

        verify(groupService).addStudent(groupId, studentId);

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void removeGroup_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> studentController.removeGroup(studentId, groupForm, groupBindingResult, filter, page,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @Test
    @WithAnonymousUser
    void removeGroup_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> studentController.removeGroup(studentId, groupForm, groupBindingResult, filter, page,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void removeGroup_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> studentController.removeGroup(studentId, groupForm, groupBindingResult, filter, page,
                redirectAttributes))
                .doesNotThrowAnyException();

        verify(groupService).removeStudent(groupId, studentId);

    }

    private static void loginWithRole(String role) {
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "test", "password", AuthorityUtils.createAuthorityList("ROLE_" + role)));
    }

    private static StudentForm studentForm(String firstName, String lastName, String email) {

        StudentForm form = new StudentForm();
        form.setFirstName(firstName);
        form.setLastName(lastName);
        form.setEmail(email);

        return form;

    }

    private static StudentGroupForm groupForm(Long groupId) {

        StudentGroupForm form = new StudentGroupForm();
        form.setGroupId(groupId);

        return form;

    }

}
