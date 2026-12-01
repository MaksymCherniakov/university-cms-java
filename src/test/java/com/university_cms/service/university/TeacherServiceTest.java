package com.university_cms.service.university;

import com.university_cms.dto.form.university.TeacherForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.dto.view.university.TeacherWithSubjects;
import com.university_cms.exception.university.TeacherHasLessonsException;
import com.university_cms.exception.university.TeacherHasOtherRolesException;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.repository.university.TeacherRepository;
import com.university_cms.service.user.UserService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherServiceTest {

    private final Long teacherId = 7L;

    private final Faculty    faculty    = new Faculty("Faculty of IT", "FIT");
    private final Department department = new Department("Software Engineering", faculty);

    /** A deactivated teacher, so the status is taken from the account, not a default value. */
    private final User    user    = inactiveUser();
    private final Teacher teacher = new Teacher(user, department);

    private final Subject databases = new Subject("Databases", "DB-101", department);

    private final Long departmentId = 3L;
    private final Long accountId    = 21L;

    /** The department that an edited teacher moves to. */
    private final Department finance = new Department("Finance", faculty);

    private final User newAccount  = new User("Maria", "Melnyk", "maria.melnyk@example.com", "hash",
            new HashSet<>());
    private final TeacherForm teacherForm = teacherForm(newAccount, departmentId);

    private final Role teacherRole = role(RoleName.TEACHER);
    private final Role staffRole   = role(RoleName.STAFF);

    @Mock
    private TeacherRepository teacherRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private TeacherService teacherService;

    @BeforeEach
    void setGeneratedIds() {
        ReflectionTestUtils.setField(user, "id", accountId);
        ReflectionTestUtils.setField(teacher, "id", teacherId);
    }

    @Test
    void delete_shouldDeleteTeacherAndAccount_whenTeacherHasNoLessonsAndOnlyRoleTeacher() {

        user.getRoles().add(teacherRole);

        when(teacherRepository.findById(teacherId)).thenReturn(Optional.of(teacher));
        when(lessonRepository.existsByTeacherId(teacherId)).thenReturn(false);

        teacherService.delete(teacherId);

        verify(teacherRepository).delete(teacher);
        verify(userService).delete(user);

    }

    @Test
    void delete_shouldDeleteNothing_whenTeacherHasLessons() {

        user.getRoles().add(teacherRole);

        when(teacherRepository.findById(teacherId)).thenReturn(Optional.of(teacher));
        when(lessonRepository.existsByTeacherId(teacherId)).thenReturn(true);

        assertThatThrownBy(() -> teacherService.delete(teacherId))
                .isInstanceOf(TeacherHasLessonsException.class);

        verify(teacherRepository, never()).delete(any());
        verify(userService, never()).delete(any());

    }

    @Test
    void delete_shouldDeleteNothing_whenAccountHasOtherRoles() {

        user.getRoles().add(teacherRole);
        user.getRoles().add(staffRole);

        when(teacherRepository.findById(teacherId)).thenReturn(Optional.of(teacher));
        when(lessonRepository.existsByTeacherId(teacherId)).thenReturn(false);

        assertThatThrownBy(() -> teacherService.delete(teacherId))
                .isInstanceOf(TeacherHasOtherRolesException.class);

        verify(teacherRepository, never()).delete(any());
        verify(userService, never()).delete(any());

    }

    @Test
    void delete_shouldDeleteNothing_whenTeacherDoesNotExist() {

        when(teacherRepository.findById(teacherId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teacherService.delete(teacherId))
                .isInstanceOf(EntityNotFoundException.class);

        verify(teacherRepository, never()).delete(any());
        verify(userService, never()).delete(any());

    }

    @Test
    void update_shouldChangeAccountDataAndDepartmentOfTeacher_whenTeacherAndDepartmentExist() {

        ArgumentCaptor<UserDataForm> changedData = ArgumentCaptor.forClass(UserDataForm.class);

        when(teacherRepository.findById(teacherId)).thenReturn(Optional.of(teacher));
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(finance));

        teacherService.update(teacherId, teacherForm);

        verify(userService).updateData(eq(accountId), changedData.capture());
        assertThat(changedData.getValue().getFirstName()).isEqualTo(teacherForm.getFirstName());
        assertThat(changedData.getValue().getLastName()).isEqualTo(teacherForm.getLastName());
        assertThat(changedData.getValue().getEmail()).isEqualTo(teacherForm.getEmail());
        assertThat(teacher.getDepartment()).isSameAs(finance);

    }

    @Test
    void update_shouldChangeNothing_whenTeacherDoesNotExist() {

        when(teacherRepository.findById(teacherId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teacherService.update(teacherId, teacherForm))
                .isInstanceOf(EntityNotFoundException.class);

        verify(userService, never()).updateData(any(), any());

    }

    @Test
    void update_shouldChangeNothing_whenDepartmentDoesNotExist() {

        when(teacherRepository.findById(teacherId)).thenReturn(Optional.of(teacher));
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teacherService.update(teacherId, teacherForm))
                .isInstanceOf(EntityNotFoundException.class);

        verify(userService, never()).updateData(any(), any());
        assertThat(teacher.getDepartment()).isSameAs(department);

    }

    @Test
    void update_shouldKeepDepartment_whenEmailIsTaken() {

        EmailTakenException emailTaken = new EmailTakenException(teacherForm.getEmail(), null);

        when(teacherRepository.findById(teacherId)).thenReturn(Optional.of(teacher));
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(finance));
        when(userService.updateData(eq(accountId), any())).thenThrow(emailTaken);

        assertThatThrownBy(() -> teacherService.update(teacherId, teacherForm))
                .isSameAs(emailTaken);

        assertThat(teacher.getDepartment()).isSameAs(department);

    }

    @Test
    void create_shouldCreateAccountWithRoleTeacherAndSaveTeacherInDepartment_whenFormIsValid() {

        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));
        when(userService.createWithOneTimePassword(newAccount.getFirstName(), newAccount.getLastName(),
                newAccount.getEmail(), RoleName.TEACHER)).thenReturn(newAccount);
        when(teacherRepository.save(any(Teacher.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Teacher createdTeacher = teacherService.create(teacherForm);

        assertThat(createdTeacher.getUser()).isSameAs(newAccount);
        assertThat(createdTeacher.getDepartment()).isSameAs(department);

    }

    @Test
    void create_shouldCreateNeitherAccountNorTeacher_whenDepartmentDoesNotExist() {

        when(departmentRepository.findById(departmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teacherService.create(teacherForm))
                .isInstanceOf(EntityNotFoundException.class);

        verify(userService, never()).createWithOneTimePassword(any(), any(), any(), any());
        verify(teacherRepository, never()).save(any());

    }

    @Test
    void create_shouldSaveNoTeacher_whenEmailIsTaken() {

        EmailTakenException emailTaken = new EmailTakenException(newAccount.getEmail(), null);

        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));
        when(userService.createWithOneTimePassword(newAccount.getFirstName(), newAccount.getLastName(),
                newAccount.getEmail(), RoleName.TEACHER)).thenThrow(emailTaken);

        assertThatThrownBy(() -> teacherService.create(teacherForm))
                .isSameAs(emailTaken);

        verify(teacherRepository, never()).save(any());

    }

    @Test
    void findAllRows_shouldTakeNameEmailStatusAndDepartmentFromLinkedRecords_whenTeachersExist() {

        when(teacherRepository.findAll(any(Sort.class))).thenReturn(List.of(teacher));

        assertThat(teacherService.findAllRows()).containsExactly(
                new TeacherRow(teacher.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                        department.getId(), department.getName(), false));

    }

    @Test
    void findActiveRows_shouldTakeNameEmailAndDepartmentFromTeachersOfTheRepository_whenActiveTeachersExist() {

        when(teacherRepository.findAllActive()).thenReturn(List.of(teacher));

        assertThat(teacherService.findActiveRows()).containsExactly(
                new TeacherRow(teacher.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                        department.getId(), department.getName(), false));

    }

    @Test
    void findWithSubjects_shouldReturnTeacherWithSubjects_whenTeacherExists() {

        when(teacherRepository.findWithUserAndDepartmentById(teacherId)).thenReturn(Optional.of(teacher));
        when(subjectRepository.findAllByTeacherId(teacherId)).thenReturn(List.of(databases));

        TeacherWithSubjects teacherWithSubjects = teacherService.findWithSubjects(teacherId);

        assertThat(teacherWithSubjects.firstName()).isEqualTo(user.getFirstName());
        assertThat(teacherWithSubjects.lastName()).isEqualTo(user.getLastName());
        assertThat(teacherWithSubjects.email()).isEqualTo(user.getEmail());
        assertThat(teacherWithSubjects.departmentName()).isEqualTo(department.getName());
        assertThat(teacherWithSubjects.active()).isFalse();
        assertThat(teacherWithSubjects.subjects()).extracting(SubjectRow::code, SubjectRow::name, SubjectRow::departmentName)
                .containsExactly(tuple(databases.getCode(), databases.getName(), department.getName()));

    }

    @Test
    void findWithSubjects_shouldReturnEmptySubjects_whenTeacherHasNoLessons() {

        when(teacherRepository.findWithUserAndDepartmentById(teacherId)).thenReturn(Optional.of(teacher));
        when(subjectRepository.findAllByTeacherId(teacherId)).thenReturn(List.of());

        assertThat(teacherService.findWithSubjects(teacherId).subjects()).isEmpty();

    }

    @Test
    void findWithSubjects_shouldThrowEntityNotFoundExceptionAndNotReadSubjects_whenTeacherDoesNotExist() {

        when(teacherRepository.findWithUserAndDepartmentById(teacherId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teacherService.findWithSubjects(teacherId))
                .isInstanceOf(EntityNotFoundException.class);

        verify(subjectRepository, never()).findAllByTeacherId(teacherId);

    }

    @Test
    void findOwnSubjects_shouldReturnSubjectsOfTeacherLinkedToAccount_whenAccountHasTeacherProfile() {

        when(teacherRepository.findByUserId(accountId)).thenReturn(Optional.of(teacher));
        when(subjectRepository.findAllByTeacherId(teacher.getId())).thenReturn(List.of(databases));

        assertThat(teacherService.findOwnSubjects(accountId)).hasValueSatisfying(subjects ->
                assertThat(subjects).extracting(SubjectRow::code, SubjectRow::name, SubjectRow::departmentName)
                        .containsExactly(tuple(databases.getCode(), databases.getName(), department.getName())));

    }

    @Test
    void findOwnSubjects_shouldReturnEmptyList_whenTeacherHasNoLessons() {

        when(teacherRepository.findByUserId(accountId)).thenReturn(Optional.of(teacher));
        when(subjectRepository.findAllByTeacherId(teacher.getId())).thenReturn(List.of());

        assertThat(teacherService.findOwnSubjects(accountId)).hasValue(List.of());

    }

    @Test
    void findOwnSubjects_shouldReturnEmptyAndNotReadSubjects_whenAccountHasNoTeacherProfile() {

        when(teacherRepository.findByUserId(accountId)).thenReturn(Optional.empty());

        assertThat(teacherService.findOwnSubjects(accountId)).isEmpty();

        verify(subjectRepository, never()).findAllByTeacherId(any());

    }

    private static User inactiveUser() {

        User inactive = new User("Ivan", "Petrenko", "ivan.petrenko@example.com", "hash", new HashSet<>());
        inactive.setActive(false);

        return inactive;

    }

    private static Role role(RoleName roleName) {

        Role role = new Role();
        role.setName(roleName.name());

        return role;

    }

    private static TeacherForm teacherForm(User account, Long departmentId) {

        TeacherForm form = new TeacherForm();
        form.setFirstName(account.getFirstName());
        form.setLastName(account.getLastName());
        form.setEmail(account.getEmail());
        form.setDepartmentId(departmentId);

        return form;

    }

}
