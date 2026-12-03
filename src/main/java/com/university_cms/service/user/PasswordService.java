package com.university_cms.service.user;

import com.university_cms.dto.form.user.ChangePasswordForm;
import com.university_cms.exception.user.PasswordNotChangedException;
import com.university_cms.exception.user.WrongPasswordException;
import com.university_cms.model.user.User;
import com.university_cms.repository.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PasswordService {

    private final UserRepository     userRepository;
    private final PasswordEncoder    passwordEncoder;
    private final UserSessionService userSessionService;

    public PasswordService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           UserSessionService userSessionService) {
        this.userRepository     = userRepository;
        this.passwordEncoder    = passwordEncoder;
        this.userSessionService = userSessionService;
    }

    @Transactional
    public void change(CurrentUser currentUser, String currentSessionId, ChangePasswordForm form) {

        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new EntityNotFoundException("User %d not found".formatted(currentUser.getId())));

        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new WrongPasswordException(user.getId());
        }

        if (form.getNewPassword().equals(form.getCurrentPassword())) {
            throw new PasswordNotChangedException(user.getId());
        }

        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        user.setPasswordChangeRequired(false);

        currentUser.setPasswordChangeRequired(false);

        userSessionService.expireOthers(currentUser, currentSessionId);

    }

}
