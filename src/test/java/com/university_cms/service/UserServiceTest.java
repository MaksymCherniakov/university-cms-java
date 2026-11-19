package com.university_cms.service;

import com.university_cms.dto.form.UserDataForm;
import com.university_cms.model.User;
import com.university_cms.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Long USER_ID = 1L;

    private static final String FIRST_NAME       = "Ivan";
    private static final String LAST_NAME        = "Petrenko";
    private static final String EMAIL_AS_TYPED   = "  Ivan.Petrenko@Example.COM ";
    private static final String NORMALIZED_EMAIL = "ivan.petrenko@example.com";

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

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

    private static UserDataForm userDataForm(String email) {

        UserDataForm form = new UserDataForm();
        form.setFirstName(FIRST_NAME);
        form.setLastName(LAST_NAME);
        form.setEmail(email);

        return form;

    }

}
