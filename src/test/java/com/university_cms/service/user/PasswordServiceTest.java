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
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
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

    private final SessionInformation currentSession =
            new SessionInformation(currentUser, "current-session", new Date());
    private final SessionInformation otherSession =
            new SessionInformation(currentUser, "other-session", new Date());

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private SessionRegistry sessionRegistry;

    @InjectMocks
    private PasswordService passwordService;

    @Test
    void change_shouldSaveNewHashAndClearFlag_whenCurrentPasswordIsCorrect() {

        user.setPasswordChangeRequired(true);

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(form.getCurrentPassword(), currentUser.getPassword())).thenReturn(true);
        when(passwordEncoder.encode(form.getNewPassword())).thenReturn(NEW_HASH);
        when(sessionRegistry.getAllSessions(currentUser, false)).thenReturn(List.of());

        passwordService.change(currentUser, currentSession.getSessionId(), form);

        assertThat(user.getPasswordHash()).isEqualTo(NEW_HASH);
        assertThat(user.isPasswordChangeRequired()).isFalse();
        assertThat(currentUser.isPasswordChangeRequired()).isFalse();

    }

    @Test
    void change_shouldExpireOtherSessionsAndKeepCurrentOne_whenPasswordIsChanged() {

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(form.getCurrentPassword(), currentUser.getPassword())).thenReturn(true);
        when(passwordEncoder.encode(form.getNewPassword())).thenReturn(NEW_HASH);
        when(sessionRegistry.getAllSessions(currentUser, false)).thenReturn(List.of(currentSession, otherSession));

        passwordService.change(currentUser, currentSession.getSessionId(), form);

        assertThat(otherSession.isExpired()).isTrue();
        assertThat(currentSession.isExpired()).isFalse();

    }

    @Test
    void change_shouldThrowWrongPasswordExceptionAndChangeNothing_whenCurrentPasswordIsWrong() {

        user.setPasswordChangeRequired(true);

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(form.getCurrentPassword(), currentUser.getPassword())).thenReturn(false);

        assertThatThrownBy(() -> passwordService.change(currentUser, currentSession.getSessionId(), form))
                .isInstanceOf(WrongPasswordException.class);

        assertThat(user.getPasswordHash()).isEqualTo(currentUser.getPassword());
        assertThat(user.isPasswordChangeRequired()).isTrue();
        assertThat(currentUser.isPasswordChangeRequired()).isTrue();
        verify(sessionRegistry, never()).getAllSessions(currentUser, false);

    }

    @Test
    void change_shouldThrowPasswordNotChangedExceptionAndChangeNothing_whenNewPasswordEqualsCurrentOne() {

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(samePasswordForm.getCurrentPassword(), currentUser.getPassword())).thenReturn(true);

        assertThatThrownBy(() -> passwordService.change(currentUser, currentSession.getSessionId(), samePasswordForm))
                .isInstanceOf(PasswordNotChangedException.class);

        assertThat(user.getPasswordHash()).isEqualTo(currentUser.getPassword());
        verify(passwordEncoder, never()).encode(samePasswordForm.getNewPassword());

    }

    @Test
    void change_shouldThrowEntityNotFoundException_whenAccountDoesNotExist() {

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> passwordService.change(currentUser, currentSession.getSessionId(), form))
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
