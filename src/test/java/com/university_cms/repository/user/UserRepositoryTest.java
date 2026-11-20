package com.university_cms.repository.user;

import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Sort;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs on the PostgreSQL from application.yaml (no embedded database). Every test runs in a transaction that is
 * rolled back at the end, so the test data does not stay in the database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    private static final String STORED_EMAIL        = "ivan.petrenko@example.com";
    private static final String EMAIL_IN_MIXED_CASE = "Ivan.Petrenko@Example.COM";
    private static final String UNKNOWN_EMAIL       = "nobody@example.com";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntityManager entityManager;

    private User savedUser;

    @BeforeEach
    void saveUser() {

        User user = new User("Ivan", "Petrenko", STORED_EMAIL, "hash", new HashSet<>());

        savedUser = userRepository.save(user);

    }

    @Test
    void findByEmail_shouldFindUser_whenEmailIsGivenInAnotherCase() {

        Optional<User> foundUser = userRepository.findByEmail(EMAIL_IN_MIXED_CASE);

        assertThat(foundUser).contains(savedUser);

    }

    @Test
    void findByEmail_shouldReturnEmpty_whenNoUserHasTheEmail() {

        assertThat(userRepository.findByEmail(UNKNOWN_EMAIL)).isEmpty();

    }

    @Test
    void existsByEmail_shouldReturnTrue_whenEmailIsGivenInAnotherCase() {

        assertThat(userRepository.existsByEmail(EMAIL_IN_MIXED_CASE)).isTrue();

    }

    @Test
    void existsByEmail_shouldReturnFalse_whenNoUserHasTheEmail() {

        assertThat(userRepository.existsByEmail(UNKNOWN_EMAIL)).isFalse();

    }

    @Test
    void findAllEmails_shouldReturnEmailsInAlphabeticalOrder_whenUsersExist() {

        userRepository.save(new User("Zed", "Last", "zed@example.com", "hash", new HashSet<>()));
        userRepository.save(new User("Adam", "First", "adam@example.com", "hash", new HashSet<>()));

        assertThat(userRepository.findAllEmails())
                .containsSubsequence("adam@example.com", STORED_EMAIL, "zed@example.com");

    }

    @Test
    void findAll_shouldLoadRolesTogetherWithUsers_whenSortedByEmail() {

        Role staff = roleRepository.findByName("STAFF").orElseThrow();
        User userWithRole = userRepository.save(
                new User("Olha", "Staff", "olha.staff@example.com", "hash", new HashSet<>(Set.of(staff))));
        entityManager.flush();
        entityManager.clear();

        List<User> users = userRepository.findAll(Sort.by("email"));

        User foundUser = users.stream()
                .filter(user -> user.getId().equals(userWithRole.getId()))
                .findFirst()
                .orElseThrow();
        boolean rolesAreLoaded = entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundUser, "roles");

        assertThat(rolesAreLoaded).isTrue();
        assertThat(foundUser.getRoles()).extracting(Role::getName).containsExactly("STAFF");

    }

}
