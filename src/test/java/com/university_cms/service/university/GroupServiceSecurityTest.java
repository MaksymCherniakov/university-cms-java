package com.university_cms.service.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.GroupMapper;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Checks @PreAuthorize of GroupService (method security, the second line of defence after the URL rules). Like
 * SubjectServiceSecurityTest, the service is a Spring bean with a security proxy; the repositories are mocks, so
 * there is no database.
 */
@SpringJUnitConfig(classes = {GroupService.class, GroupServiceSecurityTest.MethodSecurityConfig.class})
class GroupServiceSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private final Faculty   faculty = new Faculty("Test faculty", "TST");
    private final Group     group   = new Group("107", faculty);
    private final GroupForm form    = groupForm(group.getName(), 1L);

    @MockitoBean
    private GroupRepository groupRepository;

    @MockitoBean
    private FacultyRepository facultyRepository;

    @MockitoBean
    private StudentRepository studentRepository;

    @MockitoBean
    private SubjectRepository subjectRepository;

    @MockitoBean
    private GroupMapper groupMapper;

    @Autowired
    private GroupService groupService;

    @BeforeEach
    void setGroupId() {
        ReflectionTestUtils.setField(group, "id", 7L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupService.create(form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository);

    }

    @Test
    @WithAnonymousUser
    void create_shouldThrowAccessDeniedExceptionAndSaveNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupService.create(form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void create_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        when(facultyRepository.findById(form.getFacultyId())).thenReturn(Optional.of(faculty));
        when(groupRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatCode(() -> groupService.create(form)).doesNotThrowAnyException();

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupService.update(group.getId(), form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository);

    }

    @Test
    @WithAnonymousUser
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupService.update(group.getId(), form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void update_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        when(facultyRepository.findById(form.getFacultyId())).thenReturn(Optional.of(faculty));

        assertThatCode(() -> groupService.update(group.getId(), form)).doesNotThrowAnyException();

    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void findAllRows_shouldBeAllowed_whenUserIsStudent() {
        assertThatCode(groupService::findAllRows).doesNotThrowAnyException();
    }

    private static void loginWithRole(String role) {
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "test", "password", AuthorityUtils.createAuthorityList("ROLE_" + role)));
    }

    private static GroupForm groupForm(String name, Long facultyId) {

        GroupForm groupForm = new GroupForm();
        groupForm.setName(name);
        groupForm.setFacultyId(facultyId);

        return groupForm;

    }

}
