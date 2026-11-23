package com.university_cms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import static com.university_cms.model.enums.RoleName.ADMIN;
import static com.university_cms.model.enums.RoleName.OWNER;
import static com.university_cms.model.enums.RoleName.STAFF;

/**
 * Security settings. Passwords are stored only as BCrypt hashes. The users come from the only UserDetailsService bean,
 * DatabaseUserDetailsService.
 * <p>
 * Method security (@EnableMethodSecurity) is the second line of defence: the rules of the URLs below protect only the
 * HTTP paths, while @PreAuthorize on a service method protects the method itself, whoever calls it.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Expressions for @PreAuthorize; one role each, a method that two roles may call combines them with " or ". */
    public static final String HAS_ROLE_STAFF = "hasRole('STAFF')";
    public static final String HAS_ROLE_ADMIN = "hasRole('ADMIN')";
    public static final String HAS_ROLE_OWNER = "hasRole('OWNER')";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Rules are checked from top to bottom and the first match wins, so the specific rules go first and
     * anyRequest() goes last. Every rule is a point of SPEC section 2 (Roles):
     * <ul>
     *   <li>public: only the static resources and the login page; an anonymous user sees nothing else (US-5);</li>
     *   <li>/admin/**: ADMIN and OWNER (manage users and roles);</li>
     *   <li>the list of subjects (GET /subjects): any logged-in user, it is read-only (US-57); the rule must be above
     *   the rule of /subjects/**, which keeps the changes of subjects for STAFF, ADMIN and OWNER;</li>
     *   <li>deleting a subject (POST /subjects/{id}/delete): only ADMIN and OWNER, not STAFF (US-53); this rule is also
     *   above the rule of /subjects/**;</li>
     *   <li>reference data, groups, teachers and students: STAFF, ADMIN and OWNER;</li>
     *   <li>everything else (home page, schedule): any logged-in user.</li>
     * </ul>
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {

        return http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/css/**", "/js/**", "/webjars/**", "/login").permitAll()
                        .requestMatchers("/admin/**").hasAnyRole(ADMIN.name(), OWNER.name())
                        .requestMatchers(HttpMethod.GET, "/subjects").authenticated()
                        .requestMatchers(HttpMethod.POST, "/subjects/*/delete")
                        .hasAnyRole(ADMIN.name(), OWNER.name())
                        .requestMatchers("/faculties/**", "/departments/**", "/subjects/**", "/groups/**",
                                "/rooms/**", "/time-slots/**", "/teachers/**", "/students/**")
                        .hasAnyRole(STAFF.name(), ADMIN.name(), OWNER.name())
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout"))
                .build();

    }

}
