package com.university_cms.config.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static com.university_cms.config.SecurityConfig.HAS_ROLE_ADMIN;
import static com.university_cms.config.SecurityConfig.HAS_ROLE_OWNER;
import static com.university_cms.config.SecurityConfig.HAS_ROLE_STAFF;

/**
 * The action "create a subject".
 * The rule of this action is here, in one place; a method only says which action it is.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize(HAS_ROLE_STAFF + " or " + HAS_ROLE_ADMIN + " or " + HAS_ROLE_OWNER)
public @interface CanCreateSubject {
}
