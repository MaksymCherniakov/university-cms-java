package com.university_cms.service.sampledata;

import com.university_cms.model.Role;
import com.university_cms.model.User;
import com.university_cms.repository.RoleRepository;
import com.university_cms.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Creates the user accounts of sample teachers and students: the same email format, password and one role.
 */
@Component
@Profile("create-sample-data")
public class SampleUsers {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final String         passwordHash;
    private final String         emailDomain;

    /**
     * The password hash comes from application-create-sample-data.yaml,
     * the email domain (with "@") from application.yaml.
     */
    public SampleUsers(RoleRepository roleRepository, UserRepository userRepository,
                       @Value("${sample-data.password-hash}") String passwordHash,
                       @Value("${sample-data.email-domain}") String emailDomain) {

        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordHash   = passwordHash;
        this.emailDomain    = emailDomain;

    }

    /**
     * Reads a role by its name. Call it once and give the role to every new user.
     */
    public Role findRole(String roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role %s not found".formatted(roleName)));
    }

    /**
     * Creates one user (not saved yet). The email is "first.last" + the email domain (e.g. "@university.example");
     * the user stores it in lower case.
     */
    public User newUser(String firstName, String lastName, Role role) {

        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(firstName + "." + lastName + emailDomain);
        user.setPasswordHash(passwordHash);
        user.setRoles(new HashSet<>(Set.of(role)));

        return user;

    }

    /**
     * Saves all new users with one call.
     */
    public void saveAll(List<User> users) {
        userRepository.saveAll(users);
    }

}
