package com.university_cms.service.user;

import com.university_cms.dto.form.user.ChangePasswordForm;
import com.university_cms.exception.user.PasswordNotChangedException;
import com.university_cms.exception.user.WrongPasswordException;
import com.university_cms.model.user.User;
import com.university_cms.repository.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordServiceTest {

    private static final String NEW_HASH = "new-hash";

    private final User user = new User("Olena", "Shevchenko", "olena.shevchenko@test.example", "stored-hash",
            new HashSet<>());

    private final CurrentUser currentUser = new CurrentUser(7L, user.getEmail(), user.getPasswordHash(),
            AuthorityUtils.createAuthorityList("ROLE_STUDENT"), true, true);

    private final ChangePasswordForm form = changePasswordForm("OneTime123", "MyOwn123");

    private final ChangePasswordForm samePasswordForm =
            changePasswordForm(form.getCurrentPassword(), form.getCurrentPassword());

    private final String currentSessionId = "current-session";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserSessionService userSessionService;

    @InjectMocks
    private PasswordService passwordService;

    @Test
    void change_shouldSaveNewHashAndClearFlag_whenCurrentPasswordIsCorrect() {

        user.setPasswordChangeRequired(true);

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(form.getCurrentPassword(), currentUser.getPassword())).thenReturn(true);
        when(passwordEncoder.encode(form.getNewPassword())).thenReturn(NEW_HASH);

        passwordService.change(currentUser, currentSessionId, form);

        assertThat(user.getPasswordHash()).isEqualTo(NEW_HASH);
        assertThat(user.isPasswordChangeRequired()).isFalse();
        assertThat(currentUser.isPasswordChangeRequired()).isFalse();

    }

    @Test
    void change_shouldExpireOtherSessionsOfUser_whenPasswordIsChanged() {

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(form.getCurrentPassword(), currentUser.getPassword())).thenReturn(true);
        when(passwordEncoder.encode(form.getNewPassword())).thenReturn(NEW_HASH);

        passwordService.change(currentUser, currentSessionId, form);

        verify(userSessionService).expireOthers(currentUser, currentSessionId);

    }

    @Test
    void change_shouldThrowWrongPasswordExceptionAndChangeNothing_whenCurrentPasswordIsWrong() {

        user.setPasswordChangeRequired(true);

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(form.getCurrentPassword(), currentUser.getPassword())).thenReturn(false);

        assertThatThrownBy(() -> passwordService.change(currentUser, currentSessionId, form))
                .isInstanceOf(WrongPasswordException.class);

        assertThat(user.getPasswordHash()).isEqualTo(currentUser.getPassword());
        assertThat(user.isPasswordChangeRequired()).isTrue();
        assertThat(currentUser.isPasswordChangeRequired()).isTrue();
        verifyNoInteractions(userSessionService);

    }

    @Test
    void change_shouldThrowPasswordNotChangedExceptionAndChangeNothing_whenNewPasswordEqualsCurrentOne() {

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(samePasswordForm.getCurrentPassword(), currentUser.getPassword())).thenReturn(true);

        assertThatThrownBy(() -> passwordService.change(currentUser, currentSessionId, samePasswordForm))
                .isInstanceOf(PasswordNotChangedException.class);

        assertThat(user.getPasswordHash()).isEqualTo(currentUser.getPassword());
        verify(passwordEncoder, never()).encode(samePasswordForm.getNewPassword());

    }

    @Test
    void change_shouldThrowEntityNotFoundException_whenAccountDoesNotExist() {

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> passwordService.change(currentUser, currentSessionId, form))
                .isInstanceOf(EntityNotFoundException.class);

    }

    private static ChangePasswordForm changePasswordForm(String currentPassword, String newPassword) {

        ChangePasswordForm changePasswordForm = new ChangePasswordForm();
        changePasswordForm.setCurrentPassword(currentPassword);
        changePasswordForm.setNewPassword(newPassword);
        changePasswordForm.setNewPasswordRepeat(newPassword);

        return changePasswordForm;

    }

}
