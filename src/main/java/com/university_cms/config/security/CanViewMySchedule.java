package com.university_cms.config.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static com.university_cms.config.SecurityConfig.HAS_ROLE_STUDENT;
import static com.university_cms.config.SecurityConfig.HAS_ROLE_TEACHER;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize(HAS_ROLE_STUDENT + " or " + HAS_ROLE_TEACHER)
public @interface CanViewMySchedule {
}
