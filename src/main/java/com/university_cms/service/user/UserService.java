package com.university_cms.service.user;

import com.university_cms.config.security.CanAddRole;
import com.university_cms.config.security.CanCreateUser;
import com.university_cms.config.security.CanEditUser;
import com.university_cms.config.security.CanRemoveRole;
import com.university_cms.config.security.CanViewUsers;
import com.university_cms.dto.form.user.NewUserForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.dto.row.user.UserRow;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.exception.user.RoleChangeNotAllowedException;
import com.university_cms.exception.user.UserChangeNotAllowedException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.user.UserRepository;
import com.university_cms.service.time.CurrentDate;
import jakarta.persistence.EntityNotFoundException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reading users, creating accounts with a one-time password, changing their data, roles and status and resetting
 * passwords.
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    public static final Set<RoleName> ASSIGNABLE_ROLES = EnumSet.of(RoleName.STAFF, RoleName.ADMIN);

    private static final String EMAIL_CONSTRAINT = "uq_users_email_lower";

    private static final int ONE_TIME_PASSWORD_BYTES = 18;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository   userRepository;
    private final LessonRepository lessonRepository;
    private final RoleService      roleService;
    private final PasswordEncoder  passwordEncoder;
    private final SessionRegistry  sessionRegistry;
    private final CurrentDate      currentDate;

    public UserService(UserRepository userRepository, LessonRepository lessonRepository, RoleService roleService,
                       PasswordEncoder passwordEncoder, SessionRegistry sessionRegistry, CurrentDate currentDate) {
        this.userRepository   = userRepository;
        this.lessonRepository = lessonRepository;
        this.roleService      = roleService;
        this.passwordEncoder  = passwordEncoder;
        this.sessionRegistry  = sessionRegistry;
        this.currentDate      = currentDate;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public List<String> findAllEmails() {
        return userRepository.findAllEmails();
    }

    @CanViewUsers
    public List<UserRow> findAllRows() {
        return userRepository.findAll(Sort.by("email")).stream()
                .map(UserService::toRow)
                .toList();
    }

    private static UserRow toRow(User user) {

        List<RoleName> roles = user.getRoles().stream()
                .map(Role::getName)
                .map(RoleName::valueOf)
                .sorted()
                .toList();

        return new UserRow(user.getId(), user.getEmail(), user.getFirstName() + " " + user.getLastName(),
                user.isActive(), roles, roles.contains(RoleName.OWNER));

    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User %d not found".formatted(id)));
    }

    @Transactional
    public User createWithOneTimePassword(String firstName, String lastName, String email, RoleName roleName) {
        return create(firstName, lastName, email, generateOneTimePassword(), roleName, true);
    }

    @CanCreateUser
    @Transactional
    public User createStaffOrAdmin(NewUserForm form) {

        if (!ASSIGNABLE_ROLES.contains(form.getRole())) {
            throw new RoleChangeNotAllowedException(
                    "The role %s cannot be given in the admin panel".formatted(form.getRole()));
        }

        return createWithOneTimePassword(form.getFirstName(), form.getLastName(), form.getEmail(), form.getRole());

    }

    @Transactional
    public User createWithPassword(String firstName, String lastName, String email, String password,
                                   RoleName roleName) {
        return create(firstName, lastName, email, password, roleName, false);
    }

    private User create(String firstName, String lastName, String email, String password, RoleName roleName,
                        boolean passwordChangeRequired) {

        Role role = roleService.findByName(roleName.name());

        User user = new User(firstName, lastName, email, passwordEncoder.encode(password),
                new HashSet<>(Set.of(role)));
        user.setPasswordChangeRequired(passwordChangeRequired);

        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw translate(exception, user.getEmail());
        }

    }

    private static String generateOneTimePassword() {

        byte[] bytes = new byte[ONE_TIME_PASSWORD_BYTES];

        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

    }

    private static RuntimeException translate(DataIntegrityViolationException exception, String email) {

        if (exception.getCause() instanceof ConstraintViolationException violation
                && EMAIL_CONSTRAINT.equals(violation.getConstraintName())) {
            return new EmailTakenException(email, exception);
        }

        return exception;

    }

    @CanEditUser
    public UserDataForm findDataForm(Long id) {

        User user = findChangeableUser(id);

        UserDataForm form = new UserDataForm();
        form.setFirstName(user.getFirstName());
        form.setLastName(user.getLastName());
        form.setEmail(user.getEmail());

        return form;

    }

    @CanEditUser
    @Transactional
    public void deactivate(Long id, Long actorId) {

        if (id.equals(actorId)) {
            throw new UserChangeNotAllowedException("Nobody can deactivate themselves");
        }

        User user = findChangeableUser(id);

        if (lessonRepository.existsFutureByTeacherUserId(id, currentDate.today())) {
            throw new UserChangeNotAllowedException(
                    "The teacher has future lessons: give them to another teacher first");
        }

        user.setActive(false);
        expireSessions(id);

    }

    @CanEditUser
    @Transactional
    public void activate(Long id) {
        findChangeableUser(id).setActive(true);
    }

    @CanEditUser
    @Transactional
    public void resetPassword(Long id, Long actorId) {

        if (id.equals(actorId)) {
            throw new UserChangeNotAllowedException("Use \"Change password\" to change your own password");
        }

        User user = findChangeableUser(id);
        user.setPasswordHash(passwordEncoder.encode(generateOneTimePassword()));
        user.setPasswordChangeRequired(true);
        expireSessions(id);

    }

    private void expireSessions(Long userId) {

        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof CurrentUser currentUser && userId.equals(currentUser.getId())) {
                for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                    session.expireNow();
                }
            }
        }

    }

    private User findChangeableUser(Long id) {

        User user = findById(id);

        if (hasRole(user, RoleName.OWNER)) {
            throw new UserChangeNotAllowedException("The OWNER cannot be changed");
        }

        return user;

    }

    @CanEditUser
    @Transactional
    public User updateData(Long id, UserDataForm form) {

        User user = findChangeableUser(id);
        user.setFirstName(form.getFirstName());
        user.setLastName(form.getLastName());
        user.setEmail(form.getEmail());

        try {
            userRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw translate(exception, user.getEmail());
        }

        return user;

    }

    @CanEditUser
    @Transactional
    public void delete(User user) {
        userRepository.delete(user);
    }

    @CanAddRole
    @Transactional
    public void addRole(Long id, RoleName roleName) {

        User user = findChangeableUser(id, roleName);

        user.getRoles().add(roleService.findByName(roleName.name()));

    }

    @CanRemoveRole
    @Transactional
    public void removeRole(Long id, RoleName roleName) {

        User user = findChangeableUser(id, roleName);

        user.getRoles().removeIf(role -> role.getName().equals(roleName.name()));

    }

    private User findChangeableUser(Long id, RoleName roleName) {

        if (!ASSIGNABLE_ROLES.contains(roleName)) {
            throw new RoleChangeNotAllowedException(
                    "The role %s cannot be added or removed in the admin panel".formatted(roleName));
        }

        User user = findById(id);

        if (hasRole(user, RoleName.OWNER)) {
            throw new RoleChangeNotAllowedException("The roles of the OWNER cannot be changed");
        }

        return user;

    }

    private static boolean hasRole(User user, RoleName roleName) {
        return user.getRoles().stream()
                .map(Role::getName)
                .anyMatch(roleName.name()::equals);
    }

}
