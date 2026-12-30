package com.university_cms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;

import static com.university_cms.model.enums.RoleName.ADMIN;
import static com.university_cms.model.enums.RoleName.OWNER;
import static com.university_cms.model.enums.RoleName.STAFF;
import static com.university_cms.model.enums.RoleName.STUDENT;
import static com.university_cms.model.enums.RoleName.TEACHER;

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
    public static final String HAS_ROLE_STAFF   = "hasRole('STAFF')";
    public static final String HAS_ROLE_ADMIN   = "hasRole('ADMIN')";
    public static final String HAS_ROLE_OWNER   = "hasRole('OWNER')";
    public static final String HAS_ROLE_TEACHER = "hasRole('TEACHER')";
    public static final String HAS_ROLE_STUDENT = "hasRole('STUDENT')";

    private static final String[] PUBLIC_PATHS    = {"/css/**", "/js/**", "/webjars/**", "/login", "/register",
            "/error"};
    private static final String[] READ_ONLY_PAGES = {"/subjects", "/groups", "/groups/*", "/teachers", "/teachers/*"};
    private static final String[] DELETE_PATHS    = {"/subjects/*/delete", "/groups/*/delete", "/students/*/delete",
            "/teachers/*/delete"};
    private static final String[] STAFF_PATHS     = {"/faculties/**", "/departments/**", "/subjects/**",
            "/groups/**", "/rooms/**", "/time-slots/**", "/teachers/**", "/students/**", "/lessons/**"};

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry sessionRegistry) {

        return http
                .authorizeHttpRequests(SecurityConfig::accessRules)
                .addFilterAfter(new PasswordChangeRequiredFilter(), AnonymousAuthenticationFilter.class)
                .sessionManagement(session -> session
                        .maximumSessions(-1)
                        .expiredUrl("/login?expired")
                        .sessionRegistry(sessionRegistry))
                .formLogin(form -> form
                        .loginPage("/login")
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout"))
                .build();

    }

    /**
     * Rules are checked from top to bottom and the first match wins: specific rules first, anyRequest() last.
     * Every rule is a point of SPEC section 2 (Roles).
     */
    private static void accessRules(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry rules) {

        rules
                // Anonymous user sees only the login page, the static files and the error page
                .requestMatchers(PUBLIC_PATHS).permitAll()
                // The welcome page of an anonymous user (a logged-in user gets the home page on the same path)
                .requestMatchers(HttpMethod.GET, "/").permitAll()
                // The only page with data that an anonymous user opens: code, name and department of courses
                .requestMatchers(HttpMethod.GET, "/courses").permitAll()
                // Users and roles
                .requestMatchers("/admin/**").hasAnyRole(ADMIN.name(), OWNER.name())
                // Pages that every logged-in user reads
                .requestMatchers(HttpMethod.GET, READ_ONLY_PAGES).authenticated()
                // Deleting subjects, groups and students: not STAFF
                .requestMatchers(HttpMethod.POST, DELETE_PATHS).hasAnyRole(ADMIN.name(), OWNER.name())
                // All other pages of reference data, groups and people
                .requestMatchers(STAFF_PATHS).hasAnyRole(STAFF.name(), ADMIN.name(), OWNER.name())
                // Own subjects of a teacher; ADMIN and OWNER have no own subjects without the role TEACHER
                .requestMatchers("/my-courses").hasRole(TEACHER.name())
                // Own schedule of a student (through the group) and of a teacher (through the lessons)
                .requestMatchers("/my-schedule").hasAnyRole(STUDENT.name(), TEACHER.name())
                // Everything else
                .anyRequest().authenticated();

    }

}
