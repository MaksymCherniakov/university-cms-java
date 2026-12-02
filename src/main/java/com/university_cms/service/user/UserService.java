package com.university_cms.service.user;

import com.university_cms.config.security.CanAddRole;
import com.university_cms.config.security.CanEditUser;
import com.university_cms.config.security.CanRemoveRole;
import com.university_cms.config.security.CanViewUsers;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.dto.row.user.UserRow;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.exception.user.RoleChangeNotAllowedException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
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
 * Reading users, creating accounts with a one-time password and changing their data and roles. Resetting passwords
 * and deactivation are added later.
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    public static final Set<RoleName> ASSIGNABLE_ROLES = EnumSet.of(RoleName.STAFF, RoleName.ADMIN);

    private static final String EMAIL_CONSTRAINT = "uq_users_email_lower";

    private static final int ONE_TIME_PASSWORD_BYTES = 18;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository  userRepository;
    private final RoleService     roleService;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RoleService roleService, PasswordEncoder passwordEncoder) {
        this.userRepository  = userRepository;
        this.roleService     = roleService;
        this.passwordEncoder = passwordEncoder;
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
    @Transactional
    public User updateData(Long id, UserDataForm form) {

        User user = findById(id);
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
