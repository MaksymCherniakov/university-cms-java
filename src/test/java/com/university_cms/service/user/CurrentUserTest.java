package com.university_cms.service.user;

import com.university_cms.model.enums.RoleName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.AuthorityUtils;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CurrentUserTest {

    // An account with two roles and the authority of the way of login, which is not a role
    private final CurrentUser currentUser = new CurrentUser(7L, "olha.romanenko@university.example", "hash",
            AuthorityUtils.createAuthorityList("ROLE_ADMIN", "ROLE_TEACHER", "FACTOR_PASSWORD"), true);

    // The same account loaded again, for example after the next login
    private final CurrentUser sameAccount = new CurrentUser(currentUser.getId(), currentUser.getUsername(),
            currentUser.getPassword(), currentUser.getAuthorities(), currentUser.isEnabled());

    @Test
    void getRoles_shouldReturnOnlyRoles_whenAuthoritiesAlsoHaveOtherValues() {

        assertThat(currentUser.getRoles()).containsExactlyInAnyOrder(RoleName.ADMIN, RoleName.TEACHER);

    }

    @Test
    void hasRole_shouldBeTrue_whenUserHasThisRole() {

        assertThat(currentUser.hasRole(RoleName.TEACHER)).isTrue();

    }

    @Test
    void hasRole_shouldBeFalse_whenUserDoesNotHaveThisRole() {

        assertThat(currentUser.hasRole(RoleName.STUDENT)).isFalse();

    }

    @Test
    void hasAnyRole_shouldBeTrue_whenUserHasOneOfRoles() {

        assertThat(currentUser.hasAnyRole(Set.of(RoleName.STAFF, RoleName.ADMIN))).isTrue();

    }

    @Test
    void hasAnyRole_shouldBeFalse_whenUserHasNoneOfRoles() {

        assertThat(currentUser.hasAnyRole(Set.of(RoleName.STAFF, RoleName.STUDENT))).isFalse();

    }

    @Test
    void eraseCredentials_shouldRemovePasswordHash_whenLoginIsFinished() {

        currentUser.eraseCredentials();

        assertThat(currentUser.getPassword()).isNull();

    }

    @Test
    void equals_shouldBeTrue_whenBothObjectsHaveIdOfSameAccount() {

        assertThat(currentUser).isEqualTo(sameAccount).hasSameHashCodeAs(sameAccount);

    }

}
