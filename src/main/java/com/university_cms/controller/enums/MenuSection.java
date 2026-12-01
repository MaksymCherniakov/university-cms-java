package com.university_cms.controller.enums;

import com.university_cms.model.enums.RoleName;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Sections of the main menu. The navbar and the welcome page are both built from this list,
 * so a new section is added in one place. Inside a group, sections are shown in the order they are declared here.
 * <p>
 * Every section has the roles that see it in the menu. They must be the same as the rules of SecurityConfig:
 * the menu only hides a link, the server rule is what really protects the page.
 */
public enum MenuSection {

    FACULTIES("/faculties"      , "menu.faculties"  , MenuGroup.REFERENCE_DATA  , RoleName.STAFF),
    DEPARTMENTS("/departments"  , "menu.departments", MenuGroup.REFERENCE_DATA  , RoleName.STAFF),
    SUBJECTS("/subjects"        , "menu.subjects"   , MenuGroup.REFERENCE_DATA  , RoleName.STAFF, RoleName.TEACHER, RoleName.STUDENT),
    GROUPS("/groups"            , "menu.groups"     , MenuGroup.REFERENCE_DATA  , RoleName.STAFF, RoleName.TEACHER, RoleName.STUDENT),
    ROOMS("/rooms"              , "menu.rooms"      , MenuGroup.REFERENCE_DATA  , RoleName.STAFF),
    TIME_SLOTS("/time-slots"    , "menu.timeSlots"  , MenuGroup.REFERENCE_DATA  , RoleName.STAFF),
    TEACHERS("/teachers"        , "menu.teachers"   , MenuGroup.PEOPLE          , RoleName.STAFF, RoleName.TEACHER, RoleName.STUDENT),
    STUDENTS("/students"        , "menu.students"   , MenuGroup.PEOPLE          , RoleName.STAFF),
    LESSONS("/lessons"          , "menu.lessons"    , MenuGroup.SCHEDULE        , RoleName.STAFF, RoleName.TEACHER, RoleName.STUDENT),
    MY_SCHEDULE("/my-schedule"  , "menu.mySchedule" , MenuGroup.SCHEDULE        , true, RoleName.TEACHER, RoleName.STUDENT),
    MY_COURSES("/my-courses"    , "menu.myCourses"  , MenuGroup.SCHEDULE        , true, RoleName.TEACHER),
    USERS("/admin/users"        , "menu.users"      , MenuGroup.ADMINISTRATION  , RoleName.ADMIN);

    private final String path;
    private final String messageKey;

    private final MenuGroup group;

    private final Set<RoleName> roles;

    private final boolean onlyForListedRoles;

    MenuSection(String path, String messageKey, MenuGroup group, RoleName... roles) {
        this(path, messageKey, group, false, roles);
    }

    MenuSection(String path, String messageKey, MenuGroup group, boolean onlyForListedRoles, RoleName... roles) {
        this.path               = path;
        this.messageKey         = messageKey;
        this.group              = group;
        this.onlyForListedRoles = onlyForListedRoles;
        this.roles              = EnumSet.copyOf(Arrays.asList(roles));
    }

    public String getPath() {
        return path;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public MenuGroup getGroup() {
        return group;
    }

    /**
     * The roles ADMIN and OWNER see every section, whatever other roles they have (SPEC section 2), except the
     * sections only for the listed roles; any other user sees the section when at least one of their roles is in
     * the roles of the section.
     */
    public boolean isAllowedFor(Set<RoleName> userRoles) {

        if (!onlyForListedRoles && (userRoles.contains(RoleName.ADMIN) || userRoles.contains(RoleName.OWNER))) {
            return true;
        }

        return !Collections.disjoint(roles, userRoles);

    }

    /**
     * Returns all sections grouped by {@link MenuGroup}. The groups keep the order of {@link MenuGroup},
     * and the sections keep the order of this enum.
     */
    public static Map<MenuGroup, List<MenuSection>> byGroup() {
        return byGroup(EnumSet.allOf(RoleName.class));
    }

    /**
     * Returns the sections that the roles can see, grouped by {@link MenuGroup}. A group without any allowed
     * section is not in the result, so the menu does not show an empty drop-down list.
     */
    public static Map<MenuGroup, List<MenuSection>> byGroup(Set<RoleName> userRoles) {
        return Arrays.stream(values())
                .filter(section -> section.isAllowedFor(userRoles))
                .collect(Collectors.groupingBy(
                        MenuSection::getGroup,
                        () -> new EnumMap<>(MenuGroup.class),
                        Collectors.toList()));
    }

}
