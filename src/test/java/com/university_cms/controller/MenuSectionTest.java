package com.university_cms.controller;

import com.university_cms.controller.enums.MenuGroup;
import com.university_cms.controller.enums.MenuSection;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MenuSectionTest {

    @Test
    void byGroup_shouldKeepOrderOfMenuGroupEnum_whenSectionsAreGrouped() {

        Map<MenuGroup, List<MenuSection>> menuGroups = MenuSection.byGroup();

        assertThat(menuGroups.keySet())
                .containsExactly(MenuGroup.REFERENCE_DATA, MenuGroup.PEOPLE, MenuGroup.SCHEDULE);

    }

    @Test
    void byGroup_shouldPutSectionsIntoTheirGroupsInDeclarationOrder_whenSectionsAreGrouped() {

        Map<MenuGroup, List<MenuSection>> menuGroups = MenuSection.byGroup();

        assertThat(menuGroups.get(MenuGroup.REFERENCE_DATA)).containsExactly(
                MenuSection.FACULTIES, MenuSection.DEPARTMENTS, MenuSection.SUBJECTS,
                MenuSection.GROUPS, MenuSection.ROOMS, MenuSection.TIME_SLOTS);
        assertThat(menuGroups.get(MenuGroup.PEOPLE))
                .containsExactly(MenuSection.TEACHERS, MenuSection.STUDENTS);
        assertThat(menuGroups.get(MenuGroup.SCHEDULE))
                .containsExactly(MenuSection.LESSONS);

    }

    @Test
    void byGroup_shouldContainEverySectionExactlyOnce_whenSectionsAreGrouped() {

        List<MenuSection> allSections = MenuSection.byGroup().values().stream()
                .flatMap(List::stream)
                .toList();

        assertThat(allSections).containsExactlyInAnyOrder(MenuSection.values());

    }

}
