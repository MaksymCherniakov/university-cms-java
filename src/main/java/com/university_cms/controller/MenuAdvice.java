package com.university_cms.controller;

import com.university_cms.controller.enums.MenuGroup;
import com.university_cms.controller.enums.MenuSection;
import com.university_cms.model.enums.RoleName;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adds the menu to the model of every page, so the navbar fragment can render it. The menu has only the sections
 * that the roles of the logged-in user can see; an anonymous user has none.
 */
@ControllerAdvice
public class MenuAdvice {

    public static final String MENU_GROUPS_ATTRIBUTE = "menuGroups";

    private static final String ROLE_PREFIX = "ROLE_";

    @ModelAttribute(MENU_GROUPS_ATTRIBUTE)
    public Map<MenuGroup, List<MenuSection>> menuGroups(Authentication authentication) {
        return MenuSection.byGroup(rolesOf(authentication));
    }

    private static Set<RoleName> rolesOf(Authentication authentication) {

        Set<RoleName> roles = EnumSet.noneOf(RoleName.class);

        if (authentication == null) {
            return roles;
        }

        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        for (RoleName roleName : RoleName.values()) {
            if (authorities.contains(ROLE_PREFIX + roleName.name())) {
                roles.add(roleName);
            }
        }

        return roles;

    }

}
