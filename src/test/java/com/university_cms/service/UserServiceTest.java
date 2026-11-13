package com.university_cms.service;

import com.university_cms.dto.UserDataForm;
import com.university_cms.model.User;
import com.university_cms.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void updateData_changesNames_andStoresEmailInLowerCase() {
        User user = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User updatedUser = userService.updateData(1L, userDataForm("  Ivan.Petrenko@Example.COM "));

        assertThat(updatedUser.getFirstName()).isEqualTo("Ivan");
        assertThat(updatedUser.getLastName()).isEqualTo("Petrenko");
        assertThat(updatedUser.getEmail()).isEqualTo("ivan.petrenko@example.com");
    }

    @Test
    void updateData_throwsEntityNotFoundException_whenUserDoesNotExist() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateData(1L, userDataForm("ivan@example.com")))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private static UserDataForm userDataForm(String email) {
        UserDataForm form = new UserDataForm();
        form.setFirstName("Ivan");
        form.setLastName("Petrenko");
        form.setEmail(email);
        return form;
    }
}
