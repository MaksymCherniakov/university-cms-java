package com.university_cms.controller.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.SubjectService;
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
 * Checks the annotations of access on the methods of SubjectController (method security, the second line of defence
 * after the URL rules). The methods are called directly, so the URL rules of SecurityConfig do not answer instead of
 * the annotations. The controller is a Spring bean with a security proxy; the services are mocks.
 */
@SpringJUnitConfig(classes = {SubjectController.class, SubjectControllerSecurityTest.MethodSecurityConfig.class})
class SubjectControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private final Long subjectId = 5L;

    private final SubjectForm subjectForm = subjectForm("Databases", "DB-101", 1L);

    private final BindingResult      bindingResult      = new BeanPropertyBindingResult(subjectForm, "subjectForm");
    private final Model              model              = new ExtendedModelMap();
    private final RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    @MockitoBean
    private SubjectService subjectService;

    @MockitoBean
    private DepartmentService departmentService;

    @Autowired
    private SubjectController subjectController;

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> subjectController.create(subjectForm, bindingResult, model, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectService);

    }

    @Test
    @WithAnonymousUser
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> subjectController.create(subjectForm, bindingResult, model, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void create_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> subjectController.create(subjectForm, bindingResult, model, redirectAttributes))
                .doesNotThrowAnyException();

        verify(subjectService).create(subjectForm);

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> subjectController.update(subjectId, subjectForm, bindingResult, model,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectService);

    }

    @Test
    @WithAnonymousUser
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> subjectController.update(subjectId, subjectForm, bindingResult, model,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void update_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> subjectController.update(subjectId, subjectForm, bindingResult, model,
                redirectAttributes))
                .doesNotThrowAnyException();

        verify(subjectService).update(subjectId, subjectForm);

    }

    /** Only ADMIN and OWNER delete subjects: STAFF creates and edits them, but does not delete. */
    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void delete_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsNotAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> subjectController.delete(subjectId, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectService);

    }

    @Test
    @WithAnonymousUser
    void delete_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> subjectController.delete(subjectId, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void delete_shouldBeAllowed_whenUserIsAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> subjectController.delete(subjectId, redirectAttributes)).doesNotThrowAnyException();

        verify(subjectService).deleteById(subjectId);

    }

    /** Everyone logged in reads the list, so the method has no annotation of access. */
    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldBeAllowed_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatCode(() -> subjectController.list(model)).doesNotThrowAnyException();

    }

    private static void loginWithRole(String role) {
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "test", "password", AuthorityUtils.createAuthorityList("ROLE_" + role)));
    }

    private static SubjectForm subjectForm(String name, String code, Long departmentId) {

        SubjectForm form = new SubjectForm();
        form.setName(name);
        form.setCode(code);
        form.setDepartmentId(departmentId);

        return form;

    }

}
