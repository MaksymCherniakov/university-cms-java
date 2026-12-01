package com.university_cms.security;

import org.springframework.security.test.context.support.WithSecurityContext;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Like @WithMockUser, but the logged-in user is a CurrentUser, as in the application, so a controller with
 * {@code @AuthenticationPrincipal CurrentUser} gets it.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithCurrentUserSecurityContextFactory.class)
public @interface WithCurrentUser {

    String username() default "user@university.example";

    /** Role names without the prefix ROLE_, for example "STAFF". */
    String[] roles() default {};

}
