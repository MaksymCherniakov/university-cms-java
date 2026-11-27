package com.university_cms.controller;

import com.university_cms.controller.enums.MenuGroup;
import com.university_cms.controller.enums.MenuSection;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.user.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * Adds the menu to the model of every page, so the navbar fragment can render it. The menu has only the sections
 * that the roles of the logged-in user can see; an anonymous user (for example on the login page) has none.
 */
@ControllerAdvice
public class MenuAdvice {

    public static final String MENU_GROUPS_ATTRIBUTE = "menuGroups";

    @ModelAttribute(MENU_GROUPS_ATTRIBUTE)
    public Map<MenuGroup, List<MenuSection>> menuGroups(@AuthenticationPrincipal CurrentUser currentUser) {

        if (currentUser == null) {
            return MenuSection.byGroup(EnumSet.noneOf(RoleName.class));
        }

        return MenuSection.byGroup(currentUser.getRoles());

    }

}
