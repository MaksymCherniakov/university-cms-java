package com.university_cms.security;

import com.university_cms.service.user.CurrentUser;
import org.springframework.security.core.authority.AuthorityUtils;

/**
 * Builds the logged-in user the way DatabaseUserDetailsService does after the login, so the controllers get a
 * CurrentUser in the tests too.
 */
public final class TestCurrentUsers {

    public static final Long   ID       = 1L;
    public static final String PASSWORD = "password";

    private static final String ROLE_PREFIX = "ROLE_";

    private TestCurrentUsers() {
    }

    public static CurrentUser currentUser(String email, String... roles) {

        String[] authorities = new String[roles.length];

        for (int index = 0; index < roles.length; index++) {
            authorities[index] = ROLE_PREFIX + roles[index];
        }

        return new CurrentUser(ID, email, PASSWORD, AuthorityUtils.createAuthorityList(authorities), true);

    }

}
