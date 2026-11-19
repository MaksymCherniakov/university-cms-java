package com.university_cms.model.enums;

/**
 * Names of the roles. They are the same as the values of the column roles.name (see SPEC section 2); the rights of
 * a role are defined in the security configuration.
 */
public enum RoleName {
    OWNER,
    ADMIN,
    STAFF,
    TEACHER,
    STUDENT
}
