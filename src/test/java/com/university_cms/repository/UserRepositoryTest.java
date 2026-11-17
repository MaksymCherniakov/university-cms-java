package com.university_cms.repository;

import com.university_cms.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.Optional;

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

    private User savedUser;

    @BeforeEach
    void saveUser() {

        User user = new User();
        user.setEmail(STORED_EMAIL);
        user.setPasswordHash("hash");
        user.setFirstName("Ivan");
        user.setLastName("Petrenko");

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

}
