package com.university_cms.controller.university;

import com.university_cms.dto.form.university.TeacherForm;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.TeacherService;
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

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Checks the annotations of access on the methods of TeacherController (method security, the second line of defence
 * after the URL rules). The methods are called directly, so the URL rules of SecurityConfig do not answer instead of
 * the annotations. The controller is a Spring bean with a security proxy; the services are mocks.
 */
@SpringJUnitConfig(classes = {TeacherController.class, TeacherControllerSecurityTest.MethodSecurityConfig.class})
class TeacherControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private static final String USERNAME = "test";

    private final Long teacherId = 1L;

    private final TeacherForm teacherForm = new TeacherForm();

    private final Model              model              = new ExtendedModelMap();
    private final BindingResult      bindingResult      = new BeanPropertyBindingResult(teacherForm, "teacherForm");
    private final RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    @MockitoBean
    private TeacherService teacherService;

    @MockitoBean
    private DepartmentService departmentService;

    @Autowired
    private TeacherController teacherController;

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void list_shouldBeAllowed_whenUserHasAnyRole(String role) {

        loginWithRole(role);

        assertThatCode(() -> teacherController.list(model, currentUser(USERNAME, role)))
                .doesNotThrowAnyException();

        verify(teacherService).findAllRows();

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void details_shouldBeAllowed_whenUserHasAnyRole(String role) {

        loginWithRole(role);

        assertThatCode(() -> teacherController.details(teacherId, model)).doesNotThrowAnyException();

        verify(teacherService).findWithSubjects(teacherId);

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> teacherController.create(teacherForm, bindingResult, model, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(teacherService);

    }

    @Test
    @WithAnonymousUser
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> teacherController.create(teacherForm, bindingResult, model, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(teacherService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void create_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> teacherController.create(teacherForm, bindingResult, model, redirectAttributes))
                .doesNotThrowAnyException();

        verify(teacherService).create(teacherForm);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsNotAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> teacherController.update(teacherId, teacherForm, bindingResult, model,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(teacherService);

    }

    @Test
    @WithAnonymousUser
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> teacherController.update(teacherId, teacherForm, bindingResult, model,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(teacherService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void update_shouldBeAllowed_whenUserIsAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> teacherController.update(teacherId, teacherForm, bindingResult, model,
                redirectAttributes))
                .doesNotThrowAnyException();

        verify(teacherService).update(teacherId, teacherForm);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void delete_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsNotAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> teacherController.delete(teacherId, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(teacherService);

    }

    @Test
    @WithAnonymousUser
    void delete_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> teacherController.delete(teacherId, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(teacherService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void delete_shouldBeAllowed_whenUserIsAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> teacherController.delete(teacherId, redirectAttributes))
                .doesNotThrowAnyException();

        verify(teacherService).delete(teacherId);

    }

    private static void loginWithRole(String role) {
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                USERNAME, "password", AuthorityUtils.createAuthorityList("ROLE_" + role)));
    }

}
