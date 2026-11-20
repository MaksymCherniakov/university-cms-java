package com.university_cms.dto.row.user;

import com.university_cms.model.enums.RoleName;

import java.util.List;

/**
 * One row of the user table of the admin panel. The roles are sorted in the order of {@link RoleName}.
 * {@code rolesLocked} is {@code true} for the OWNER: nobody changes the roles of the OWNER (SPEC section 2).
 */
public record UserRow(Long id, String email, String fullName, boolean active, List<RoleName> roles, boolean rolesLocked) {
}
