package com.university_cms.service.university;

import com.university_cms.dto.form.university.StudentForm;
import com.university_cms.dto.form.user.RegistrationForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.dto.row.university.GroupOption;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.exception.university.StudentHasOtherRolesException;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.service.user.UserService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The test data are the fields below. JUnit creates a new instance of the class for every test, so a test can put a
 * student into the group without touching the other tests.
 */
@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    private final Pageable firstPage = PageRequest.of(0, 20, Sort.by("user.lastName", "user.firstName", "id"));

    private final Faculty faculty  = new Faculty("Faculty of IT", "FIT");
    private final Group   group107 = new Group("107", faculty);

    private final Long groupId = 5L;

    private final Student shevchenkoOlena   = student("Olena", "Shevchenko", true);
    private final Student tymoshenkoIhor    = student("Ihor", "Tymoshenko", false);

    private final User newAccount = new User("Maria", "Melnyk", "maria.melnyk@example.com", "hash", new HashSet<>());

    private final StudentForm formWithoutGroup = studentForm(newAccount, null);
    private final StudentForm formWithGroup    = studentForm(newAccount, groupId);

    private final RegistrationForm registrationForm = registrationForm(newAccount);

    private final Long studentId = 11L;
    private final Long accountId = 21L;

    /** The roles that the tests of deleting give to the account of the student. */
    private final Role studentRole = role(RoleName.STUDENT);
    private final Role staffRole   = role(RoleName.STAFF);

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private StudentService studentService;

    @BeforeEach
    void setIds() {
        ReflectionTestUtils.setField(shevchenkoOlena, "id", studentId);
        ReflectionTestUtils.setField(shevchenkoOlena.getUser(), "id", accountId);
    }

    @Test
    void delete_shouldRemoveStudentFromGroupAndDeleteStudentAndThenAccount_whenAccountHasOnlyRoleStudent() {

        User account = shevchenkoOlena.getUser();
        account.getRoles().add(studentRole);
        group107.addStudent(shevchenkoOlena);

        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.of(shevchenkoOlena));

        studentService.delete(studentId);

        assertThat(group107.getStudents()).isEmpty();
        assertThat(shevchenkoOlena.getGroup()).isNull();

        InOrder deleteOrder = inOrder(studentRepository, userService);
        deleteOrder.verify(studentRepository).delete(shevchenkoOlena);
        deleteOrder.verify(userService).delete(account);

    }

    @Test
    void delete_shouldDeleteStudentAndAccount_whenStudentHasNoGroup() {

        shevchenkoOlena.getUser().getRoles().add(studentRole);

        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.of(shevchenkoOlena));

        studentService.delete(studentId);

        verify(studentRepository).delete(shevchenkoOlena);
        verify(userService).delete(shevchenkoOlena.getUser());

    }

    @Test
    void delete_shouldThrowStudentHasOtherRolesExceptionAndDeleteNothing_whenAccountHasOtherRoles() {

        shevchenkoOlena.getUser().getRoles().add(studentRole);
        shevchenkoOlena.getUser().getRoles().add(staffRole);
        group107.addStudent(shevchenkoOlena);

        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.of(shevchenkoOlena));

        assertThatThrownBy(() -> studentService.delete(studentId))
                .isInstanceOf(StudentHasOtherRolesException.class);

        assertThat(shevchenkoOlena.getGroup()).isSameAs(group107);
        verify(studentRepository, never()).delete(any());
        verify(userService, never()).delete(any());

    }

    @Test
    void delete_shouldThrowEntityNotFoundException_whenStudentDoesNotExist() {

        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.delete(studentId))
                .isInstanceOf(EntityNotFoundException.class);

        verify(userService, never()).delete(any());

    }

    @Test
    void findOwnGroup_shouldReturnGroupWithShortNameOfFaculty_whenStudentIsInGroup() {

        group107.addStudent(shevchenkoOlena);

        when(studentRepository.findWithGroupByUserId(accountId)).thenReturn(Optional.of(shevchenkoOlena));

        assertThat(studentService.findOwnGroup(accountId))
                .contains(new GroupOption(group107.getId(), faculty.getShortName() + "-" + group107.getName()));

    }

    @Test
    void findOwnGroup_shouldReturnEmpty_whenStudentHasNoGroup() {

        when(studentRepository.findWithGroupByUserId(accountId)).thenReturn(Optional.of(shevchenkoOlena));

        assertThat(studentService.findOwnGroup(accountId)).isEmpty();

    }

    @Test
    void findOwnGroup_shouldReturnEmpty_whenAccountHasNoStudentProfile() {

        when(studentRepository.findWithGroupByUserId(accountId)).thenReturn(Optional.empty());

        assertThat(studentService.findOwnGroup(accountId)).isEmpty();

    }

    @Test
    void update_shouldChangeNamesAndEmailOfAccountOfStudent_whenStudentExists() {

        ArgumentCaptor<UserDataForm> changedData = ArgumentCaptor.forClass(UserDataForm.class);

        when(studentRepository.findById(studentId)).thenReturn(Optional.of(shevchenkoOlena));

        studentService.update(studentId, formWithoutGroup);

        verify(userService).updateData(eq(accountId), changedData.capture());
        assertThat(changedData.getValue().getFirstName()).isEqualTo(formWithoutGroup.getFirstName());
        assertThat(changedData.getValue().getLastName()).isEqualTo(formWithoutGroup.getLastName());
        assertThat(changedData.getValue().getEmail()).isEqualTo(formWithoutGroup.getEmail());

    }

    @Test
    void update_shouldNotChangeGroup_whenFormHasGroup() {

        group107.addStudent(tymoshenkoIhor);

        when(studentRepository.findById(studentId)).thenReturn(Optional.of(tymoshenkoIhor));

        studentService.update(studentId, formWithGroup);

        assertThat(tymoshenkoIhor.getGroup()).isSameAs(group107);
        verify(groupRepository, never()).findById(any());

    }

    @Test
    void update_shouldChangeNothing_whenStudentDoesNotExist() {

        when(studentRepository.findById(studentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.update(studentId, formWithoutGroup))
                .isInstanceOf(EntityNotFoundException.class);

        verify(userService, never()).updateData(any(), any());

    }

    @Test
    void create_shouldCreateAccountWithRoleStudentAndSaveStudentWithoutGroup_whenGroupIsNotChosen() {

        stubAccountCreation();
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Student createdStudent = studentService.create(formWithoutGroup);

        assertThat(createdStudent.getUser()).isSameAs(newAccount);
        assertThat(createdStudent.getGroup()).isNull();
        verify(groupRepository, never()).findById(any());

    }

    @Test
    void register_shouldCreateAccountWithOwnPasswordAndSaveStudentWithoutGroup_whenFormIsValid() {

        when(userService.createWithPassword(registrationForm.getFirstName(), registrationForm.getLastName(),
                registrationForm.getEmail(), registrationForm.getPassword(), RoleName.STUDENT)).thenReturn(newAccount);
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Student registeredStudent = studentService.register(registrationForm);

        assertThat(registeredStudent.getUser()).isSameAs(newAccount);
        assertThat(registeredStudent.getGroup()).isNull();
        verify(userService, never()).createWithOneTimePassword(any(), any(), any(), any());

    }

    @Test
    void create_shouldPutNewStudentIntoGroup_whenGroupIsChosen() {

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        stubAccountCreation();
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Student createdStudent = studentService.create(formWithGroup);

        assertThat(createdStudent.getGroup()).isSameAs(group107);
        assertThat(group107.getStudents()).containsExactly(createdStudent);

    }

    @Test
    void create_shouldCreateNeitherAccountNorStudent_whenGroupDoesNotExist() {

        when(groupRepository.findById(groupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.create(formWithGroup))
                .isInstanceOf(EntityNotFoundException.class);

        verify(userService, never()).createWithOneTimePassword(any(), any(), any(), any());
        verify(studentRepository, never()).save(any());

    }

    @Test
    void create_shouldSaveNoStudent_whenEmailIsTaken() {

        EmailTakenException emailTaken = new EmailTakenException(newAccount.getEmail(), null);

        when(userService.createWithOneTimePassword(newAccount.getFirstName(), newAccount.getLastName(),
                newAccount.getEmail(), RoleName.STUDENT)).thenThrow(emailTaken);

        assertThatThrownBy(() -> studentService.create(formWithoutGroup))
                .isSameAs(emailTaken);

        verify(studentRepository, never()).save(any());

    }

    @Test
    void findPage_shouldReadFirstPageOfAllStudentsAndTakeDataFromLinkedRecords_whenFilterIsAll() {

        group107.addStudent(shevchenkoOlena);

        User user = shevchenkoOlena.getUser();

        when(studentRepository.findAll(firstPage)).thenReturn(new PageImpl<>(List.of(shevchenkoOlena), firstPage, 1));

        assertThat(studentService.findPage(StudentService.ALL_GROUPS, 0).getContent()).containsExactly(
                new StudentRow(shevchenkoOlena.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                        group107.getId(), faculty.getShortName(), group107.getName(), true));

    }

    @Test
    void findPage_shouldReadStudentsWithoutGroupAndLeaveGroupEmpty_whenFilterIsNone() {

        User user = tymoshenkoIhor.getUser();

        when(studentRepository.findPageWithoutGroup(firstPage))
                .thenReturn(new PageImpl<>(List.of(tymoshenkoIhor), firstPage, 1));

        assertThat(studentService.findPage(StudentService.WITHOUT_GROUP, 0).getContent()).containsExactly(
                new StudentRow(tymoshenkoIhor.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                        null, null, null, false));

    }

    @Test
    void findPage_shouldReadStudentsOfGroup_whenFilterIsGroupId() {

        group107.addStudent(shevchenkoOlena);

        when(studentRepository.findPageByGroupId(groupId, firstPage))
                .thenReturn(new PageImpl<>(List.of(shevchenkoOlena), firstPage, 1));

        assertThat(studentService.findPage(groupId.toString(), 0).getContent())
                .extracting(StudentRow::groupName)
                .containsExactly(group107.getName());

    }

    @Test
    void findPage_shouldKeepPageNumberAndTotalOfRepository_whenLaterPageIsRequested() {

        Pageable thirdPage = firstPage.next().next();

        when(studentRepository.findAll(thirdPage)).thenReturn(new PageImpl<>(List.of(tymoshenkoIhor), thirdPage, 41));

        var page = studentService.findPage(StudentService.ALL_GROUPS, thirdPage.getPageNumber());

        assertThat(page.getNumber()).isEqualTo(thirdPage.getPageNumber());
        assertThat(page.getTotalPages()).isEqualTo(3);

    }

    @Test
    void findPage_shouldReadFirstPage_whenPageNumberIsNegative() {

        when(studentRepository.findAll(firstPage)).thenReturn(new PageImpl<>(List.of(), firstPage, 0));

        assertThat(studentService.findPage(StudentService.ALL_GROUPS, -1).getNumber()).isZero();

    }

    @Test
    void findPage_shouldThrowEntityNotFoundException_whenFilterIsNotNumber() {

        assertThatThrownBy(() -> studentService.findPage("abc", 0))
                .isInstanceOf(EntityNotFoundException.class);

    }

    private void stubAccountCreation() {
        when(userService.createWithOneTimePassword(newAccount.getFirstName(), newAccount.getLastName(),
                newAccount.getEmail(), RoleName.STUDENT)).thenReturn(newAccount);
    }

    private static RegistrationForm registrationForm(User account) {

        String password = "Secret123";

        RegistrationForm form = new RegistrationForm();
        form.setFirstName(account.getFirstName());
        form.setLastName(account.getLastName());
        form.setEmail(account.getEmail());
        form.setPassword(password);
        form.setPasswordRepeat(password);

        return form;

    }

    private static StudentForm studentForm(User account, Long groupId) {

        StudentForm form = new StudentForm();
        form.setFirstName(account.getFirstName());
        form.setLastName(account.getLastName());
        form.setEmail(account.getEmail());
        form.setGroupId(groupId);

        return form;

    }

    private static Role role(RoleName roleName) {

        Role role = new Role();
        role.setName(roleName.name());

        return role;

    }

    private static Student student(String firstName, String lastName, boolean active) {

        String email = (firstName + "." + lastName + "@example.com").toLowerCase();

        User user = new User(firstName, lastName, email, "hash", new HashSet<>());
        user.setActive(active);

        return new Student(user);

    }

}
