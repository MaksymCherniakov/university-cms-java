package com.university_cms.service.user;

import com.university_cms.dto.form.user.NewUserForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.user.UserRepository;
import com.university_cms.service.time.CurrentDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Checks @PreAuthorize of UserService (method security, the second line of defence after the URL rules). The Mockito
 * tests of UserServiceTest create the service with "new", so the annotations do not work there. Here the service is a
 * Spring bean with a security proxy; the repository, RoleService and the password encoder are mocks, so there is no
 * database.
 * <p>
 * Every test logs in a fake user with @WithMockUser (or @WithAnonymousUser) and calls a method of the service.
 */
@SpringJUnitConfig(classes = {UserService.class, UserServiceSecurityTest.MethodSecurityConfig.class})
class UserServiceSecurityTest {

    private static final Long USER_ID       = 1L;
    private static final Long OTHER_USER_ID = 2L;

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private LessonRepository lessonRepository;

    @MockitoBean
    private SessionRegistry sessionRegistry;

    @MockitoBean
    private CurrentDate currentDate;

    @MockitoBean
    private RoleService roleService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserService userService;

    @Test
    @WithMockUser(roles = "STAFF")
    void addRole_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        assertThatThrownBy(() -> userService.addRole(USER_ID, RoleName.STAFF))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void removeRole_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        assertThatThrownBy(() -> userService.removeRole(USER_ID, RoleName.STAFF))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void findAllRows_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        assertThatThrownBy(userService::findAllRows)
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void delete_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        User user = new User("Ivan", "Petrenko", "ivan@test.example", "hash", new HashSet<>());

        assertThatThrownBy(() -> userService.delete(user))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_shouldPassSecurityCheck_whenUserIsAdmin() {

        User user = new User("Ivan", "Petrenko", "ivan@test.example", "hash", new HashSet<>());

        assertThatCode(() -> userService.delete(user)).doesNotThrowAnyException();

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void updateData_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        UserDataForm form = new UserDataForm();

        assertThatThrownBy(() -> userService.updateData(USER_ID, form))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void createStaffOrAdmin_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        NewUserForm form = new NewUserForm();

        assertThatThrownBy(() -> userService.createStaffOrAdmin(form))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void findDataForm_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        assertThatThrownBy(() -> userService.findDataForm(USER_ID))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void deactivate_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        assertThatThrownBy(() -> userService.deactivate(USER_ID, OTHER_USER_ID))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void activate_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        assertThatThrownBy(() -> userService.activate(USER_ID))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "STAFF")
    void resetPassword_shouldThrowAccessDeniedException_whenUserIsNotAdminOrOwner() {

        assertThatThrownBy(() -> userService.resetPassword(USER_ID, OTHER_USER_ID))
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithAnonymousUser
    void findAllRows_shouldThrowAccessDeniedException_whenUserIsAnonymous() {

        assertThatThrownBy(userService::findAllRows)
                .isInstanceOf(AccessDeniedException.class);

    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void findAllRows_shouldReturnRows_whenUserIsAdmin() {

        when(userRepository.findAll(any(Sort.class))).thenReturn(List.of());

        assertThat(userService.findAllRows()).isEmpty();

    }

    @Test
    @WithMockUser(roles = "OWNER")
    void addRole_shouldPassSecurityCheck_whenUserIsOwner() {

        User user = new User("Ivan", "Petrenko", "ivan@test.example", "hash", new HashSet<>());
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        assertThatCode(() -> userService.addRole(USER_ID, RoleName.STAFF)).doesNotThrowAnyException();

    }

    @Test
    @WithAnonymousUser
    void findAllEmails_shouldReturnEmails_whenUserIsAnonymous() {

        when(userRepository.findAllEmails()).thenReturn(List.of("ivan@test.example"));

        assertThat(userService.findAllEmails()).containsExactly("ivan@test.example");

    }

}
