package com.university_cms.security;

import com.university_cms.service.user.CurrentUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

public class WithCurrentUserSecurityContextFactory implements WithSecurityContextFactory<WithCurrentUser> {

    @Override
    public SecurityContext createSecurityContext(WithCurrentUser annotation) {

        CurrentUser currentUser = TestCurrentUsers.currentUser(annotation.username(), annotation.roles());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(currentUser,
                currentUser.getPassword(), currentUser.getAuthorities()));

        return context;

    }

}
