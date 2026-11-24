package com.university_cms.service.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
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

import java.util.HashSet;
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
    private final Student   student = new Student(new User("Ivan", "Petrenko", "ivan@test.example", "hash", new HashSet<>()));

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

    @MockitoBean
    private LessonRepository lessonRepository;

    @Autowired
    private GroupService groupService;

    /** The ids are read once, so a call of the service in a lambda has no other call that can throw. */
    private Long groupId;
    private Long studentId;

    @BeforeEach
    void setIds() {

        ReflectionTestUtils.setField(group, "id", 7L);
        ReflectionTestUtils.setField(student, "id", 10L);

        groupId = group.getId();
        studentId = student.getId();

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

        assertThatThrownBy(() -> groupService.update(groupId, form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository);

    }

    @Test
    @WithAnonymousUser
    void update_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupService.update(groupId, form))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void update_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group));
        when(facultyRepository.findById(form.getFacultyId())).thenReturn(Optional.of(faculty));

        assertThatCode(() -> groupService.update(groupId, form)).doesNotThrowAnyException();

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void addStudent_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupService.addStudent(groupId, studentId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository, studentRepository);

    }

    @Test
    @WithAnonymousUser
    void addStudent_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupService.addStudent(groupId, studentId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository, studentRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void addStudent_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group));
        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.of(student));

        assertThatCode(() -> groupService.addStudent(groupId, studentId)).doesNotThrowAnyException();

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void removeStudent_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupService.removeStudent(groupId, studentId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository, studentRepository);

    }

    @Test
    @WithAnonymousUser
    void removeStudent_shouldThrowAccessDeniedExceptionAndChangeNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupService.removeStudent(groupId, studentId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository, studentRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void removeStudent_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        group.addStudent(student);

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group));
        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.of(student));

        assertThatCode(() -> groupService.removeStudent(groupId, studentId)).doesNotThrowAnyException();

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void findStudentCandidates_shouldThrowAccessDeniedException_whenUserIsTeacherOrStudent(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupService.findStudentCandidates(groupId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(studentRepository);

    }

    @Test
    @WithAnonymousUser
    void findStudentCandidates_shouldThrowAccessDeniedException_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupService.findStudentCandidates(groupId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(studentRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void findStudentCandidates_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatCode(() -> groupService.findStudentCandidates(groupId)).doesNotThrowAnyException();

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void deleteById_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsNotAdminOrOwner(String role) {

        loginWithRole(role);

        assertThatThrownBy(() -> groupService.deleteById(groupId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository, studentRepository, lessonRepository);

    }

    @Test
    @WithAnonymousUser
    void deleteById_shouldThrowAccessDeniedExceptionAndDeleteNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> groupService.deleteById(groupId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(groupRepository, studentRepository, lessonRepository);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void deleteById_shouldBeAllowed_whenUserIsAdminOrOwner(String role) {

        loginWithRole(role);

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group));

        assertThatCode(() -> groupService.deleteById(groupId)).doesNotThrowAnyException();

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
