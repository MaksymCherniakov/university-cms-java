package com.university_cms.service.user;

import com.university_cms.model.enums.RoleName;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * The logged-in user as Spring Security keeps it in the session. A controller gets it with
 * {@code @AuthenticationPrincipal CurrentUser currentUser}.
 * <p>
 * It holds the id of the account instead of the JPA entity User: the object lives in the session for the whole visit,
 * and an entity there would be detached (its lazy links fail) and would keep old data after an ADMIN changes it.
 * When a service needs fresh data, it loads them by the id.
 * <p>
 * The roles are read from the authorities once, when the object is created, so the code asks {@link #hasRole} instead
 * of looking for "ROLE_..." strings itself. Like the authorities, they are the roles at the moment of the login.
 */
public final class CurrentUser implements UserDetails, CredentialsContainer {

    private static final String ROLE_PREFIX = "ROLE_";

    private final Long                   id;
    private final String                 email;
    private final List<GrantedAuthority> authorities;
    private final boolean                enabled;
    private final Set<RoleName>          roles;

    private String  passwordHash;
    private boolean passwordChangeRequired;

    public CurrentUser(Long id, String email, String passwordHash, Collection<? extends GrantedAuthority> authorities,
                       boolean enabled) {
        this(id, email, passwordHash, authorities, enabled, false);
    }

    public CurrentUser(Long id, String email, String passwordHash, Collection<? extends GrantedAuthority> authorities,
                       boolean enabled, boolean passwordChangeRequired) {

        this.passwordChangeRequired = passwordChangeRequired;
        this.id           = id;
        this.email        = email;
        this.passwordHash = passwordHash;
        this.authorities  = List.copyOf(authorities);
        this.enabled      = enabled;
        this.roles        = rolesOf(this.authorities);

    }

    public Long getId() {
        return id;
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    public void setPasswordChangeRequired(boolean passwordChangeRequired) {
        this.passwordChangeRequired = passwordChangeRequired;
    }

    public Set<RoleName> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public boolean hasRole(RoleName role) {
        return roles.contains(role);
    }

    public boolean hasAnyRole(Set<RoleName> wantedRoles) {

        for (RoleName role : wantedRoles) {
            if (roles.contains(role)) {
                return true;
            }
        }

        return false;

    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public Collection<GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }

    private static Set<RoleName> rolesOf(List<GrantedAuthority> authorities) {

        Set<RoleName> roles = EnumSet.noneOf(RoleName.class);

        for (GrantedAuthority authority : authorities) {
            for (RoleName role : RoleName.values()) {
                if ((ROLE_PREFIX + role.name()).equals(authority.getAuthority())) {
                    roles.add(role);
                }
            }
        }

        return roles;

    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CurrentUser currentUser && Objects.equals(id, currentUser.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

}
