package com.university_cms.service.user;

import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.dto.row.user.UserRow;
import com.university_cms.exception.user.RoleChangeNotAllowedException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.university_cms.config.SecurityConfig.HAS_ROLE_ADMIN;
import static com.university_cms.config.SecurityConfig.HAS_ROLE_OWNER;

/**
 * Reading users and changing their data and roles. Creating accounts, passwords and deactivation are added later.
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    /**
     * The roles that the admin panel adds and removes (US-40). STUDENT and TEACHER need a profile (a group, a
     * department), so they are not changed here; OWNER is never assigned or removed in the application.
     */
    public static final Set<RoleName> ASSIGNABLE_ROLES = EnumSet.of(RoleName.STAFF, RoleName.ADMIN);

    private final UserRepository userRepository;
    private final RoleService    roleService;

    public UserService(UserRepository userRepository, RoleService roleService) {
        this.userRepository = userRepository;
        this.roleService    = roleService;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public List<String> findAllEmails() {
        return userRepository.findAllEmails();
    }

    @PreAuthorize(HAS_ROLE_ADMIN + " or " + HAS_ROLE_OWNER)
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

    @PreAuthorize(HAS_ROLE_ADMIN + " or " + HAS_ROLE_OWNER)
    @Transactional
    public User updateData(Long id, UserDataForm form) {

        User user = findById(id);
        user.setFirstName(form.getFirstName());
        user.setLastName(form.getLastName());
        user.setEmail(form.getEmail());

        return user;

    }

    /** Adding a role the user already has changes nothing. */
    @PreAuthorize(HAS_ROLE_ADMIN + " or " + HAS_ROLE_OWNER)
    @Transactional
    public void addRole(Long id, RoleName roleName) {

        User user = findChangeableUser(id, roleName);

        user.getRoles().add(roleService.findByName(roleName.name()));

    }

    /** Removing a role the user does not have changes nothing. */
    @PreAuthorize(HAS_ROLE_ADMIN + " or " + HAS_ROLE_OWNER)
    @Transactional
    public void removeRole(Long id, RoleName roleName) {

        User user = findChangeableUser(id, roleName);

        user.getRoles().removeIf(role -> role.getName().equals(roleName.name()));

    }

    /** Checks the rules for a change of roles and returns the user, whose roles are then changed by the caller. */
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
