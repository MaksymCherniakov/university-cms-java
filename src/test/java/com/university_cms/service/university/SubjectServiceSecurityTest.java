package com.university_cms.service.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.SubjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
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

    private static final Long DEPARTMENT_ID = 1L;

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

    @Autowired
    private SubjectService subjectService;

    @Test
    @WithMockUser(roles = "TEACHER")
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsTeacher() {

        assertThatThrownBy(() -> subjectService.create(subjectForm()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsStudent() {

        assertThatThrownBy(() -> subjectService.create(subjectForm()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @Test
    @WithAnonymousUser
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> subjectService.create(subjectForm()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subjectRepository);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void create_shouldBeAllowed_whenUserIsStaff() {
        assertCreateIsAllowed();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_shouldBeAllowed_whenUserIsAdmin() {
        assertCreateIsAllowed();
    }

    @Test
    @WithMockUser(roles = "OWNER")
    void create_shouldBeAllowed_whenUserIsOwner() {
        assertCreateIsAllowed();
    }

    /** Everyone logged in reads the list (US-57), so findAllRows has no @PreAuthorize. */
    @Test
    @WithMockUser(roles = "STUDENT")
    void findAllRows_shouldBeAllowed_whenUserIsStudent() {

        assertThatCode(subjectService::findAllRows).doesNotThrowAnyException();

    }

    private void assertCreateIsAllowed() {

        Department department = new Department("Software Engineering", new Faculty("Faculty of IT", "FIT"));

        when(departmentRepository.findById(DEPARTMENT_ID)).thenReturn(Optional.of(department));
        when(subjectRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatCode(() -> subjectService.create(subjectForm())).doesNotThrowAnyException();

    }

    private static SubjectForm subjectForm() {

        SubjectForm form = new SubjectForm();
        form.setName("Databases");
        form.setCode("DB-101");
        form.setDepartmentId(DEPARTMENT_ID);

        return form;

    }

}
