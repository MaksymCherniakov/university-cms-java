package com.university_cms.service.user;

import com.university_cms.dto.form.user.NewUserForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.exception.user.UserChangeNotAllowedException;
import com.university_cms.exception.user.UserChangeNotAllowedException.Reason;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.user.UserRepository;
import com.university_cms.service.time.CurrentDate;
import jakarta.persistence.EntityNotFoundException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Long USER_ID = 1L;

    private static final String FIRST_NAME       = "Ivan";
    private static final String LAST_NAME        = "Petrenko";
    private static final String EMAIL_AS_TYPED   = "  Ivan.Petrenko@Example.COM ";
    private static final String NORMALIZED_EMAIL = "ivan.petrenko@example.com";

    private static final String ONE_TIME_PASSWORD_HASH = "one-time-password-hash";

    private static final String OWN_PASSWORD      = "Secret123";
    private static final String OWN_PASSWORD_HASH = "own-password-hash";

    private final String emailConstraint = "uq_users_email_lower";
    private final String otherConstraint = "ck_users_email_normalized";

    private final Role studentRole = role(RoleName.STUDENT.name());

    private final User userToChange = new User("Olena", "Shevchenko", "olena.shevchenko@test.example", "hash",
            new HashSet<>());

    private final User ownerUser = new User("Main", "Owner", "owner@test.example", "hash",
            new HashSet<>(Set.of(role("OWNER"))));

    private final LocalDate today = LocalDate.of(2026, 9, 1);

    private final Long actorId = 2L;

    private final CurrentUser sessionOwner = new CurrentUser(USER_ID, userToChange.getEmail(),
            userToChange.getPasswordHash(), AuthorityUtils.createAuthorityList("ROLE_STAFF"), true);
    private final CurrentUser otherSessionOwner = new CurrentUser(actorId, "other@test.example", "hash",
            AuthorityUtils.createAuthorityList("ROLE_ADMIN"), true);

    private final SessionInformation openSession = new SessionInformation(sessionOwner, "open-session", new Date());
    private final SessionInformation otherUserSession =
            new SessionInformation(otherSessionOwner, "other-user-session", new Date());

    private final NewUserForm newAdminForm = newUserForm(RoleName.ADMIN);

    @Mock
    private UserRepository userRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private SessionRegistry sessionRegistry;

    @Mock
    private CurrentDate currentDate;

    @Mock
    private RoleService roleService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void createWithOneTimePassword_shouldSaveActiveUserWithRoleAndHashThatMustBeChanged_whenEmailIsFree() {

        when(roleService.findByName(studentRole.getName())).thenReturn(studentRole);
        when(passwordEncoder.encode(anyString())).thenReturn(ONE_TIME_PASSWORD_HASH);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User createdUser = userService.createWithOneTimePassword(FIRST_NAME, LAST_NAME, EMAIL_AS_TYPED,
                RoleName.STUDENT);

        assertThat(createdUser.getFirstName()).isEqualTo(FIRST_NAME);
        assertThat(createdUser.getLastName()).isEqualTo(LAST_NAME);
        assertThat(createdUser.getEmail()).isEqualTo(NORMALIZED_EMAIL);
        assertThat(createdUser.getPasswordHash()).isEqualTo(ONE_TIME_PASSWORD_HASH);
        assertThat(createdUser.isPasswordChangeRequired()).isTrue();
        assertThat(createdUser.isActive()).isTrue();
        assertThat(createdUser.getRoles()).containsExactly(studentRole);

    }

    @Test
    void createWithPassword_shouldSaveUserWithHashOfGivenPasswordThatIsNotToBeChanged_whenEmailIsFree() {

        when(roleService.findByName(studentRole.getName())).thenReturn(studentRole);
        when(passwordEncoder.encode(OWN_PASSWORD)).thenReturn(OWN_PASSWORD_HASH);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User createdUser = userService.createWithPassword(FIRST_NAME, LAST_NAME, EMAIL_AS_TYPED, OWN_PASSWORD,
                RoleName.STUDENT);

        assertThat(createdUser.getEmail()).isEqualTo(NORMALIZED_EMAIL);
        assertThat(createdUser.getPasswordHash()).isEqualTo(OWN_PASSWORD_HASH);
        assertThat(createdUser.isPasswordChangeRequired()).isFalse();
        assertThat(createdUser.isActive()).isTrue();
        assertThat(createdUser.getRoles()).containsExactly(studentRole);

    }

    @Test
    void createWithPassword_shouldThrowEmailTakenException_whenDatabaseRejectsDuplicateEmail() {

        DataIntegrityViolationException duplicate = violationOf(emailConstraint);

        when(roleService.findByName(studentRole.getName())).thenReturn(studentRole);
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(duplicate);

        assertThatThrownBy(() -> userService.createWithPassword(FIRST_NAME, LAST_NAME, NORMALIZED_EMAIL,
                OWN_PASSWORD, RoleName.STUDENT))
                .isInstanceOf(EmailTakenException.class)
                .hasCause(duplicate);

    }

    @Test
    void createWithOneTimePassword_shouldEncodeNewRandomPasswordEveryTime_whenSeveralUsersAreCreated() {

        ArgumentCaptor<String> passwords = ArgumentCaptor.forClass(String.class);

        when(roleService.findByName(studentRole.getName())).thenReturn(studentRole);
        when(passwordEncoder.encode(passwords.capture())).thenReturn(ONE_TIME_PASSWORD_HASH);

        userService.createWithOneTimePassword(FIRST_NAME, LAST_NAME, NORMALIZED_EMAIL, RoleName.STUDENT);
        userService.createWithOneTimePassword(FIRST_NAME, LAST_NAME, NORMALIZED_EMAIL, RoleName.STUDENT);

        assertThat(passwords.getAllValues()).doesNotHaveDuplicates()
                .allSatisfy(password -> assertThat(password).hasSize(24));

    }

    @Test
    void createWithOneTimePassword_shouldThrowEmailTakenException_whenDatabaseRejectsDuplicateEmail() {

        DataIntegrityViolationException duplicate = violationOf(emailConstraint);

        when(roleService.findByName(studentRole.getName())).thenReturn(studentRole);
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(duplicate);

        assertThatThrownBy(() -> userService.createWithOneTimePassword(FIRST_NAME, LAST_NAME, NORMALIZED_EMAIL,
                RoleName.STUDENT))
                .isInstanceOf(EmailTakenException.class)
                .hasCause(duplicate);

    }

    @Test
    void createWithOneTimePassword_shouldThrowErrorOfDatabase_whenAnotherConstraintIsViolated() {

        DataIntegrityViolationException otherViolation = violationOf(otherConstraint);

        when(roleService.findByName(studentRole.getName())).thenReturn(studentRole);
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(otherViolation);

        assertThatThrownBy(() -> userService.createWithOneTimePassword(FIRST_NAME, LAST_NAME, NORMALIZED_EMAIL,
                RoleName.STUDENT))
                .isSameAs(otherViolation);

    }

    @Test
    void updateData_shouldChangeNamesAndStoreEmailInLowerCase_whenUserExists() {

        User user = new User("Old", "Name", "old.name@test.example", "hash", new HashSet<>());

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        User updatedUser = userService.updateData(USER_ID, userDataForm(EMAIL_AS_TYPED));

        assertThat(updatedUser.getFirstName()).isEqualTo(FIRST_NAME);
        assertThat(updatedUser.getLastName()).isEqualTo(LAST_NAME);
        assertThat(updatedUser.getEmail()).isEqualTo(NORMALIZED_EMAIL);

    }

    @Test
    void updateData_shouldThrowEntityNotFoundException_whenUserDoesNotExist() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        UserDataForm form = userDataForm(NORMALIZED_EMAIL);

        assertThatThrownBy(() -> userService.updateData(USER_ID, form))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void updateData_shouldThrowEmailTakenException_whenDatabaseRejectsEmailOfAnotherUser() {

        DataIntegrityViolationException duplicate = violationOf(emailConstraint);
        UserDataForm form = userDataForm(NORMALIZED_EMAIL);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(userToChange));
        doThrow(duplicate).when(userRepository).flush();

        assertThatThrownBy(() -> userService.updateData(USER_ID, form))
                .isInstanceOf(EmailTakenException.class)
                .hasCause(duplicate);

    }

    @Test
    void delete_shouldDeleteAccount_whenAccountIsGiven() {

        userService.delete(userToChange);

        verify(userRepository).delete(userToChange);

    }

    @Test
    void updateData_shouldThrowErrorOfDatabase_whenAnotherConstraintIsViolated() {

        DataIntegrityViolationException otherViolation = violationOf(otherConstraint);
        UserDataForm form = userDataForm(NORMALIZED_EMAIL);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(userToChange));
        doThrow(otherViolation).when(userRepository).flush();

        assertThatThrownBy(() -> userService.updateData(USER_ID, form))
                .isSameAs(otherViolation);

    }

    @Test
    void addRole_shouldAddRole_whenRoleIsStaff() {

        User user = new User("Ivan", "Petrenko", "ivan@test.example", "hash", new HashSet<>());
        Role staff = role("STAFF");
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(roleService.findByName("STAFF")).thenReturn(staff);

        userService.addRole(USER_ID, RoleName.STAFF);

        assertThat(user.getRoles()).containsExactly(staff);

    }

    @Test
    void removeRole_shouldRemoveOnlyThatRole_whenUserHasAdminAndStaff() {

        User user = new User("Ivan", "Petrenko", "ivan@test.example", "hash",
                new HashSet<>(Set.of(role("ADMIN"), role("STAFF"))));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        userService.removeRole(USER_ID, RoleName.ADMIN);

        assertThat(user.getRoles()).extracting(Role::getName).containsExactly("STAFF");

    }

    @Test
    void removeRole_shouldExpireSessionsOfUser_whenRoleIsRemoved() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(userToChange));
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(sessionOwner));
        when(sessionRegistry.getAllSessions(sessionOwner, false)).thenReturn(List.of(openSession));

        userService.removeRole(USER_ID, RoleName.STAFF);

        assertThat(openSession.isExpired()).isTrue();

    }

    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"OWNER", "TEACHER", "STUDENT"})
    void addRole_shouldThrowUserChangeNotAllowedException_whenRoleIsNotAssignable(RoleName roleName) {

        assertThatThrownBy(() -> userService.addRole(USER_ID, roleName))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.ROLE_NOT_ASSIGNABLE);

    }

    @Test
    void addRole_shouldThrowUserChangeNotAllowedException_whenUserIsOwner() {

        User owner = new User("Main", "Owner", "owner@test.example", "hash", new HashSet<>(Set.of(role("OWNER"))));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(owner));

        assertThatThrownBy(() -> userService.addRole(USER_ID, RoleName.ADMIN))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.OWNER_ROLES);

    }

    @Test
    void removeRole_shouldThrowUserChangeNotAllowedException_whenUserIsOwner() {

        User owner = new User("Main", "Owner", "owner@test.example", "hash", new HashSet<>(Set.of(role("OWNER"))));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(owner));

        assertThatThrownBy(() -> userService.removeRole(USER_ID, RoleName.STAFF))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.OWNER_ROLES);

    }

    @Test
    void createStaffOrAdmin_shouldCreateUserWithGivenRoleAndOneTimePassword_whenRoleIsAssignable() {

        Role adminRole = role(RoleName.ADMIN.name());

        when(roleService.findByName(adminRole.getName())).thenReturn(adminRole);
        when(passwordEncoder.encode(anyString())).thenReturn(ONE_TIME_PASSWORD_HASH);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User createdUser = userService.createStaffOrAdmin(newAdminForm);

        assertThat(createdUser.getEmail()).isEqualTo(newAdminForm.getEmail());
        assertThat(createdUser.getRoles()).containsExactly(adminRole);
        assertThat(createdUser.isPasswordChangeRequired()).isTrue();

    }

    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"OWNER", "TEACHER", "STUDENT"})
    void createStaffOrAdmin_shouldThrowUserChangeNotAllowedException_whenRoleIsNotAssignable(RoleName roleName) {

        assertThatThrownBy(() -> userService.createStaffOrAdmin(newUserForm(roleName)))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.ROLE_NOT_ASSIGNABLE);

        verify(userRepository, never()).saveAndFlush(any(User.class));

    }

    @Test
    void findDataForm_shouldReturnDataOfUser_whenUserExists() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(userToChange));

        UserDataForm form = userService.findDataForm(USER_ID);

        assertThat(form.getFirstName()).isEqualTo(userToChange.getFirstName());
        assertThat(form.getLastName()).isEqualTo(userToChange.getLastName());
        assertThat(form.getEmail()).isEqualTo(userToChange.getEmail());

    }

    @Test
    void findDataForm_shouldThrowUserChangeNotAllowedException_whenUserIsOwner() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(ownerUser));

        assertThatThrownBy(() -> userService.findDataForm(USER_ID))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.OWNER_LOCKED);

    }

    @Test
    void updateData_shouldThrowUserChangeNotAllowedException_whenUserIsOwner() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(ownerUser));

        UserDataForm form = userDataForm("new.owner@test.example");

        assertThatThrownBy(() -> userService.updateData(USER_ID, form))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.OWNER_LOCKED);

        assertThat(ownerUser.getEmail()).isNotEqualTo(form.getEmail());

    }

    @Test
    void deactivate_shouldDeactivateUserAndExpireOnlyTheirSessions_whenUserCanBeDeactivated() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(userToChange));
        when(currentDate.today()).thenReturn(today);
        when(lessonRepository.existsFutureByTeacherUserId(USER_ID, today)).thenReturn(false);
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(sessionOwner, otherSessionOwner));
        when(sessionRegistry.getAllSessions(sessionOwner, false)).thenReturn(List.of(openSession));

        userService.deactivate(USER_ID, actorId);

        assertThat(userToChange.isActive()).isFalse();
        assertThat(openSession.isExpired()).isTrue();
        assertThat(otherUserSession.isExpired()).isFalse();
        verify(sessionRegistry, never()).getAllSessions(otherSessionOwner, false);

    }

    @Test
    void deactivate_shouldThrowUserChangeNotAllowedException_whenUserDeactivatesThemselves() {

        assertThatThrownBy(() -> userService.deactivate(USER_ID, USER_ID))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.SELF_DEACTIVATION);

        assertThat(userToChange.isActive()).isTrue();

    }

    @Test
    void deactivate_shouldThrowUserChangeNotAllowedException_whenUserIsOwner() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(ownerUser));

        assertThatThrownBy(() -> userService.deactivate(USER_ID, actorId))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.OWNER_LOCKED);

        assertThat(ownerUser.isActive()).isTrue();

    }

    @Test
    void deactivate_shouldThrowUserChangeNotAllowedException_whenTeacherHasFutureLessons() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(userToChange));
        when(currentDate.today()).thenReturn(today);
        when(lessonRepository.existsFutureByTeacherUserId(USER_ID, today)).thenReturn(true);

        assertThatThrownBy(() -> userService.deactivate(USER_ID, actorId))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.TEACHER_HAS_LESSONS);

        assertThat(userToChange.isActive()).isTrue();

    }

    @Test
    void activate_shouldActivateUser_whenUserIsDeactivated() {

        userToChange.setActive(false);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(userToChange));

        userService.activate(USER_ID);

        assertThat(userToChange.isActive()).isTrue();

    }

    @Test
    void resetPassword_shouldSetNewHashRequireChangeAndExpireSessions_whenUserIsAnotherUser() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(userToChange));
        when(passwordEncoder.encode(anyString())).thenReturn(ONE_TIME_PASSWORD_HASH);
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(sessionOwner));
        when(sessionRegistry.getAllSessions(sessionOwner, false)).thenReturn(List.of(openSession));

        userService.resetPassword(USER_ID, actorId);

        assertThat(userToChange.getPasswordHash()).isEqualTo(ONE_TIME_PASSWORD_HASH);
        assertThat(userToChange.isPasswordChangeRequired()).isTrue();
        assertThat(openSession.isExpired()).isTrue();

    }

    @Test
    void resetPassword_shouldThrowUserChangeNotAllowedException_whenUserResetsOwnPassword() {

        assertThatThrownBy(() -> userService.resetPassword(USER_ID, USER_ID))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.SELF_PASSWORD_RESET);

        verify(passwordEncoder, never()).encode(anyString());

    }

    @Test
    void resetPassword_shouldThrowUserChangeNotAllowedException_whenUserIsOwner() {

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(ownerUser));

        assertThatThrownBy(() -> userService.resetPassword(USER_ID, actorId))
                .isInstanceOf(UserChangeNotAllowedException.class)
                .hasFieldOrPropertyWithValue("reason", Reason.OWNER_LOCKED);

        verify(passwordEncoder, never()).encode(anyString());

    }

    private static NewUserForm newUserForm(RoleName roleName) {

        NewUserForm form = new NewUserForm();
        form.setFirstName(FIRST_NAME);
        form.setLastName(LAST_NAME);
        form.setEmail(NORMALIZED_EMAIL);
        form.setRole(roleName);

        return form;

    }

    private static DataIntegrityViolationException violationOf(String constraint) {
        return new DataIntegrityViolationException("Database error",
                new ConstraintViolationException("Database error", new SQLException(), constraint));
    }

    private static Role role(String name) {

        Role role = new Role();
        role.setName(name);

        return role;

    }

    private static UserDataForm userDataForm(String email) {

        UserDataForm form = new UserDataForm();
        form.setFirstName(FIRST_NAME);
        form.setLastName(LAST_NAME);
        form.setEmail(email);

        return form;

    }

}
