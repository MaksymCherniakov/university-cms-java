package com.university_cms.service;

import com.university_cms.dto.UserDataForm;
import com.university_cms.model.User;
import com.university_cms.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Reading users and changing their data. Creating accounts, passwords, roles and deactivation are added together with
 * Spring Security.
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User %d not found".formatted(id)));
    }

    /** The email is stored in lower case (rule 5); uniqueness is guarded by the unique index on lower(email). */
    @Transactional
    public User updateData(Long id, UserDataForm form) {

        User user = findById(id);
        user.setFirstName(form.getFirstName());
        user.setLastName(form.getLastName());
        user.setEmail(normalizeEmail(form.getEmail()));

        return user;

    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

}
