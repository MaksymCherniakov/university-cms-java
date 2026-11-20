package com.university_cms.service.user;

import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseUserDetailsServiceTest {

    private static final String STORED_EMAIL  = "olha.romanenko@university.example";
    private static final String PASSWORD_HASH = "hash";

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private DatabaseUserDetailsService databaseUserDetailsService;

    @Test
    void loadUserByUsername_shouldFindUserAndGiveRoleAuthorities_whenUserExists() {

        Role admin = new Role();
        admin.setName("ADMIN");
        User user = new User("Olha", "Romanenko", STORED_EMAIL, PASSWORD_HASH, new HashSet<>(Set.of(admin)));
        when(userRepository.findByEmailWithRoles(STORED_EMAIL)).thenReturn(Optional.of(user));

        UserDetails userDetails = databaseUserDetailsService.loadUserByUsername(STORED_EMAIL);

        assertThat(userDetails.getUsername()).isEqualTo(STORED_EMAIL);
        assertThat(userDetails.getPassword()).isEqualTo(PASSWORD_HASH);
        assertThat(userDetails.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
        assertThat(userDetails.isEnabled()).isTrue();

    }

    @Test
    void loadUserByUsername_shouldReturnDisabledUser_whenUserIsDeactivated() {

        User user = new User("Olha", "Romanenko", STORED_EMAIL, PASSWORD_HASH, new HashSet<>());
        user.setActive(false);
        when(userRepository.findByEmailWithRoles(STORED_EMAIL)).thenReturn(Optional.of(user));

        UserDetails userDetails = databaseUserDetailsService.loadUserByUsername(STORED_EMAIL);

        assertThat(userDetails.isEnabled()).isFalse();

    }

    @Test
    void loadUserByUsername_shouldThrowUsernameNotFoundException_whenUserDoesNotExist() {

        when(userRepository.findByEmailWithRoles(STORED_EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> databaseUserDetailsService.loadUserByUsername(STORED_EMAIL))
                .isInstanceOf(UsernameNotFoundException.class);

    }

}
