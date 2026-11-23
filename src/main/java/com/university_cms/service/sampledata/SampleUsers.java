package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.UserData;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.user.RoleRepository;
import com.university_cms.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Creates the user accounts of sample data: the same email format, password and one role.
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

    public Role findRole(String roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role %s not found".formatted(roleName)));
    }

    public User newUser(String firstName, String lastName, Role role) {

        return new User(firstName, lastName, firstName + "." + lastName + emailDomain, passwordHash,
                new HashSet<>(Set.of(role)));

    }

    /** Creates the users of sample-data.json that are not teachers or students (ADMIN, STAFF). */
    public List<User> create(List<UserData> userDataList) {

        // All roles are loaded with one query, not one query per user.
        Map<String, Role> roles = roleRepository.findAll().stream()
                .collect(Collectors.toMap(Role::getName, role -> role));

        List<User> users = userDataList.stream()
                .map(userData -> {
                    Role role = Objects.requireNonNull(roles.get(userData.role()),
                            "sample-data.json: no role " + userData.role());
                    return newUser(userData.firstName(), userData.lastName(), role);
                })
                .toList();

        saveAll(users);

        return users;

    }

    public void saveAll(List<User> users) {
        userRepository.saveAll(users);
    }

}
