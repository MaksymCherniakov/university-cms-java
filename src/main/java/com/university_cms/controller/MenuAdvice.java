package com.university_cms.controller;

import com.university_cms.controller.enums.MenuGroup;
import com.university_cms.controller.enums.MenuSection;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Map;

/**
 * Adds the menu to the model of every page, so the navbar fragment can render it.
 */
@ControllerAdvice
public class MenuAdvice {

    public static final String MENU_GROUPS_ATTRIBUTE = "menuGroups";

    @ModelAttribute(MENU_GROUPS_ATTRIBUTE)
    public Map<MenuGroup, List<MenuSection>> menuGroups() {
        return MenuSection.byGroup();
    }
}
