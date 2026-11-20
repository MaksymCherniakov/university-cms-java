package com.university_cms.service;

import com.university_cms.dto.form.UserDataForm;
import com.university_cms.model.User;
import com.university_cms.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    public List<String> findAllEmails() {
        return userRepository.findAllEmails();
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User %d not found".formatted(id)));
    }

    @Transactional
    public User updateData(Long id, UserDataForm form) {

        User user = findById(id);
        user.setFirstName(form.getFirstName());
        user.setLastName(form.getLastName());
        user.setEmail(form.getEmail());

        return user;

    }

}
