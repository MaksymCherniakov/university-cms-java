package com.university_cms.controller;

import com.university_cms.controller.enums.MenuGroup;
import com.university_cms.controller.enums.MenuSection;
import com.university_cms.model.enums.RoleName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MenuSectionTest {

    @Test
    void byGroup_shouldKeepOrderOfMenuGroupEnum_whenSectionsAreGrouped() {

        Map<MenuGroup, List<MenuSection>> menuGroups = MenuSection.byGroup();

        assertThat(menuGroups.keySet())
                .containsExactly(MenuGroup.REFERENCE_DATA, MenuGroup.PEOPLE, MenuGroup.SCHEDULE,
                        MenuGroup.ADMINISTRATION);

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
                .containsExactly(MenuSection.LESSONS, MenuSection.MY_SCHEDULE, MenuSection.MY_COURSES);
        assertThat(menuGroups.get(MenuGroup.ADMINISTRATION))
                .containsExactly(MenuSection.USERS);

    }

    @Test
    void byGroup_shouldContainEverySectionExactlyOnce_whenSectionsAreGrouped() {

        List<MenuSection> allSections = MenuSection.byGroup().values().stream()
                .flatMap(List::stream)
                .toList();

        assertThat(allSections).containsExactlyInAnyOrder(MenuSection.values());

    }


    @Test
    void byGroup_shouldHideAdministrationGroup_whenUserIsStaff() {

        Map<MenuGroup, List<MenuSection>> menuGroups = MenuSection.byGroup(EnumSet.of(RoleName.STAFF));

        assertThat(menuGroups).doesNotContainKey(MenuGroup.ADMINISTRATION);

    }

    @Test
    void byGroup_shouldShowOnlySubjectsAndGroupsOfReferenceData_whenUserIsTeacherOrStudent() {

        for (RoleName role : EnumSet.of(RoleName.TEACHER, RoleName.STUDENT)) {
            Map<MenuGroup, List<MenuSection>> menuGroups = MenuSection.byGroup(EnumSet.of(role));

            assertThat(menuGroups.get(MenuGroup.REFERENCE_DATA))
                    .containsExactly(MenuSection.SUBJECTS, MenuSection.GROUPS);
        }

    }

    @Test
    void byGroup_shouldShowOnlyTeachersOfPeople_whenUserIsTeacherOrStudent() {

        for (RoleName role : EnumSet.of(RoleName.TEACHER, RoleName.STUDENT)) {
            Map<MenuGroup, List<MenuSection>> menuGroups = MenuSection.byGroup(EnumSet.of(role));

            assertThat(menuGroups.get(MenuGroup.PEOPLE)).containsExactly(MenuSection.TEACHERS);
        }

    }

    @Test
    void byGroup_shouldShowEverySectionExceptMyCoursesAndMySchedule_whenUserIsAdminOrOwner() {

        for (RoleName role : EnumSet.of(RoleName.ADMIN, RoleName.OWNER)) {
            List<MenuSection> sections = MenuSection.byGroup(EnumSet.of(role)).values().stream()
                    .flatMap(List::stream)
                    .toList();

            assertThat(sections).doesNotContain(MenuSection.MY_COURSES, MenuSection.MY_SCHEDULE)
                    .hasSize(MenuSection.values().length - 2);
        }

    }

    @Test
    void byGroup_shouldShowMyCoursesAndMySchedule_whenUserIsTeacherAlsoWithAdminRole() {

        assertThat(MenuSection.byGroup(EnumSet.of(RoleName.TEACHER)).get(MenuGroup.SCHEDULE))
                .containsExactly(MenuSection.LESSONS, MenuSection.MY_SCHEDULE, MenuSection.MY_COURSES);
        assertThat(MenuSection.byGroup(EnumSet.of(RoleName.TEACHER, RoleName.ADMIN)).get(MenuGroup.SCHEDULE))
                .containsExactly(MenuSection.LESSONS, MenuSection.MY_SCHEDULE, MenuSection.MY_COURSES);

    }

    @Test
    void byGroup_shouldHideMyCoursesAndMySchedule_whenUserIsStaff() {

        assertThat(MenuSection.byGroup(EnumSet.of(RoleName.STAFF)).get(MenuGroup.SCHEDULE))
                .containsExactly(MenuSection.LESSONS);

    }

    @Test
    void byGroup_shouldShowMyScheduleAndHideMyCourses_whenUserIsStudent() {

        assertThat(MenuSection.byGroup(EnumSet.of(RoleName.STUDENT)).get(MenuGroup.SCHEDULE))
                .containsExactly(MenuSection.LESSONS, MenuSection.MY_SCHEDULE);

    }

}
