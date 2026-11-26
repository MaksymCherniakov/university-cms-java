package com.university_cms.controller.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.form.university.GroupStudentForm;
import com.university_cms.service.university.FacultyService;
import com.university_cms.service.university.GroupService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.Authentication;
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
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Checks the annotations of access on the methods of GroupController (method security, the second line of defence
 * after the URL rules). The methods are called directly, so the URL rules of SecurityConfig do not answer instead of
 * the annotations. The controller is a Spring bean with a security proxy; the services are mocks.
 */
@SpringJUnitConfig(classes = {GroupController.class, GroupControllerSecurityTest.MethodSecurityConfig.class})
class GroupControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private final Long groupId   = 7L;
    private final Long studentId = 10L;

    private final GroupForm        groupForm   = groupForm("107", 1L);
    private final GroupStudentForm studentForm = studentForm(studentId);

    private final BindingResult      groupBindingResult   = new BeanPropertyBindingResult(groupForm, "groupForm");
    private final BindingResult      studentBindingResult = new BeanPropertyBindingResult(studentForm, "studentForm");
    private final Model              model                = new ExtendedModelMap();
    private final RedirectAttributes redirectAttributes   = new RedirectAttributesModelMap();

    @MockitoBean
    private GroupService groupService;

    @MockitoBean
    private FacultyService facultyService;

    @Autowired
    private GroupController groupController;

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupController.create(groupForm, groupBindingResult, model, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @Test
    @WithAnonymousUser
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupController.create(groupForm, groupBindingResult, model, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void create_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> groupController.create(groupForm, groupBindingResult, model, redirectAttributes))
                .doesNotThrowAnyException();

        verify(groupService).create(groupForm);

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupController.update(groupId, groupForm, groupBindingResult, model,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @Test
    @WithAnonymousUser
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupController.update(groupId, groupForm, groupBindingResult, model,
                redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void update_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> groupController.update(groupId, groupForm, groupBindingResult, model,
                redirectAttributes))
                .doesNotThrowAnyException();

        verify(groupService).update(groupId, groupForm);

    }

    /** Only ADMIN and OWNER delete groups: STAFF creates, changes and fills groups, but does not delete them. */
    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void delete_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsNotAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupController.delete(groupId, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @Test
    @WithAnonymousUser
    void delete_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupController.delete(groupId, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void delete_shouldBeAllowed_whenUserIsAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> groupController.delete(groupId, redirectAttributes)).doesNotThrowAnyException();

        verify(groupService).deleteById(groupId);

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void addStudent_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        Authentication authentication = loginWithRole(role);

        assertThatThrownBy(() -> groupController.addStudent(groupId, studentForm, studentBindingResult, model,
                authentication, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void addStudent_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        Authentication authentication = loginWithRole(role);

        assertThatCode(() -> groupController.addStudent(groupId, studentForm, studentBindingResult, model,
                authentication, redirectAttributes))
                .doesNotThrowAnyException();

        verify(groupService).addStudent(groupId, studentId);

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void removeStudent_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupController.removeStudent(groupId, studentId, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @Test
    @WithAnonymousUser
    void removeStudent_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupController.removeStudent(groupId, studentId, redirectAttributes))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void removeStudent_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> groupController.removeStudent(groupId, studentId, redirectAttributes))
                .doesNotThrowAnyException();

        verify(groupService).removeStudent(groupId, studentId);

    }

    /** Everyone logged in reads the list and the page of a group, so these methods have no annotation of access. */
    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldBeAllowed_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatCode(() -> groupController.list(model)).doesNotThrowAnyException();

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void details_shouldBeAllowedAndNotLoadCandidates_whenUserIsTeacherOrStudent(String role) {

        Authentication authentication = loginWithRole(role);

        assertThatCode(() -> groupController.details(groupId, model, authentication)).doesNotThrowAnyException();

        verify(groupService).findDetails(groupId);
        verifyNoMoreInteractions(groupService);

    }

    private static Authentication loginWithRole(String role) {

        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                "test", "password", AuthorityUtils.createAuthorityList("ROLE_" + role));

        TestSecurityContextHolder.setAuthentication(authentication);

        return authentication;

    }

    private static GroupForm groupForm(String name, Long facultyId) {

        GroupForm form = new GroupForm();
        form.setName(name);
        form.setFacultyId(facultyId);

        return form;

    }

    private static GroupStudentForm studentForm(Long studentId) {

        GroupStudentForm form = new GroupStudentForm();
        form.setStudentId(studentId);

        return form;

    }

}
