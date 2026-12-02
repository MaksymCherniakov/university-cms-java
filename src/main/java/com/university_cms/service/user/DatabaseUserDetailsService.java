package com.university_cms.service.user;

import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.user.UserRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Connects the table users to Spring Security: the email is the login, every role name becomes the authority
 * ROLE_<name>, and a deactivated user (active = false) cannot log in. The result is a CurrentUser, so controllers get
 * the id of the logged-in account without one more query.
 */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private static final String ROLE_PREFIX = "ROLE_";

    private final UserRepository userRepository;

    public DatabaseUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public CurrentUser loadUserByUsername(String email) {

        User user = userRepository.findByEmailWithRoles(email)
                .orElseThrow(() -> new UsernameNotFoundException("User %s not found".formatted(email)));

        List<GrantedAuthority> authorities = user.getRoles().stream()
                .map(Role::getName)
                .<GrantedAuthority>map(roleName -> new SimpleGrantedAuthority(ROLE_PREFIX + roleName))
                .toList();

        return new CurrentUser(user.getId(), user.getEmail(), user.getPasswordHash(), authorities, user.isActive(),
                user.isPasswordChangeRequired());

    }

}
