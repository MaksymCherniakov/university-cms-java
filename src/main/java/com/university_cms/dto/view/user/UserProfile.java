package com.university_cms.dto.view.user;

import com.university_cms.model.enums.RoleName;

import java.util.List;

/**
 * Data of the page "Profile". The roles are sorted in the order of {@link RoleName}.
 */
public record UserProfile(String fullName, String email, List<RoleName> roles) {
}
