package com.university_cms.service.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Subject;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.SubjectMapper;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Checks @PreAuthorize of SubjectService (method security, the second line of defence after the URL rules). Like
 * UserServiceSecurityTest, the service is a Spring bean with a security proxy; the repositories and the mapper are
 * mocks, so there is no database.
 */
@SpringJUnitConfig(classes = {SubjectService.class, SubjectServiceSecurityTest.MethodSecurityConfig.class})
class SubjectServiceSecurityTest {

    private static final Long SUBJECT_ID    = 5L;
    private static final Long DEPARTMENT_ID = 1L;

    private static final String DEPARTMENT_NAME    = "Software Engineering";
    private static final String FACULTY_NAME       = "Faculty of IT";
    private static final String FACULTY_SHORT_NAME = "FIT";

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    @MockitoBean
    private SubjectRepository subjectRepository;

    @MockitoBean
    private DepartmentRepository departmentRepository;

    @MockitoBean
    private SubjectMapper subjectMapper;

    @MockitoBean
    private LessonRepository lessonRepository;

    @Autowired
    private SubjectService subjectService;

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        SubjectForm form = subjectForm();

        assertThatThrownBy(() -> subjectService.create(form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @Test
    @WithAnonymousUser
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsAnonymous() {

        SubjectForm form = subjectForm();

        assertThatThrownBy(() -> subjectService.create(form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void create_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertCreateIsAllowed();

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        SubjectForm form = subjectForm();

        assertThatThrownBy(() -> subjectService.update(SUBJECT_ID, form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @Test
    @WithAnonymousUser
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        SubjectForm form = subjectForm();

        assertThatThrownBy(() -> subjectService.update(SUBJECT_ID, form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void update_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertUpdateIsAllowed();

    }

    /** Only ADMIN and OWNER delete subjects (US-53): STAFF does not, although STAFF creates and edits them. */
    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void deleteById_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsNotAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> subjectService.deleteById(SUBJECT_ID))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @Test
    @WithAnonymousUser
    void deleteById_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> subjectService.deleteById(SUBJECT_ID))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void deleteById_shouldBeAllowed_whenUserIsAdminOrOwner(String role) {

        loginWithRole(role);

        Subject subject = new Subject("Databases", "DB-101", department());

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));

        assertThatCode(() -> subjectService.deleteById(SUBJECT_ID)).doesNotThrowAnyException();

    }

    /** Everyone logged in reads the list (US-57), so findAllRows has no @PreAuthorize. */
    @Test
    @WithMockUser(roles = "STUDENT")
    void findAllRows_shouldBeAllowed_whenUserIsStudent() {

        assertThatCode(subjectService::findAllRows).doesNotThrowAnyException();

    }

    private static void loginWithRole(String role) {
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "test", "password", AuthorityUtils.createAuthorityList("ROLE_" + role)));
    }

    private void assertCreateIsAllowed() {

        Department department = department();

        when(departmentRepository.findById(DEPARTMENT_ID)).thenReturn(Optional.of(department));
        when(subjectRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        SubjectForm form = subjectForm();

        assertThatCode(() -> subjectService.create(form)).doesNotThrowAnyException();

    }

    private void assertUpdateIsAllowed() {

        Department department = department();
        Subject subject = new Subject("Old name", "OLD-1", department);

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(departmentRepository.findById(DEPARTMENT_ID)).thenReturn(Optional.of(department));

        SubjectForm form = subjectForm();

        assertThatCode(() -> subjectService.update(SUBJECT_ID, form)).doesNotThrowAnyException();

    }

    private static Department department() {
        return new Department(DEPARTMENT_NAME, new Faculty(FACULTY_NAME, FACULTY_SHORT_NAME));
    }

    private static SubjectForm subjectForm() {

        SubjectForm form = new SubjectForm();
        form.setName("Databases");
        form.setCode("DB-101");
        form.setDepartmentId(DEPARTMENT_ID);

        return form;

    }

}
