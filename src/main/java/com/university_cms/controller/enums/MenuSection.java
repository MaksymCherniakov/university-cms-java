package com.university_cms.controller.enums;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Sections of the main menu. The navbar and the welcome page are both built from this list,
 * so a new section is added in one place. Inside a group, sections are shown in the order they are declared here.
 */
public enum MenuSection {

    FACULTIES("/faculties", "menu.faculties", MenuGroup.REFERENCE_DATA),
    DEPARTMENTS("/departments", "menu.departments", MenuGroup.REFERENCE_DATA),
    SUBJECTS("/subjects", "menu.subjects", MenuGroup.REFERENCE_DATA),
    GROUPS("/groups", "menu.groups", MenuGroup.REFERENCE_DATA),
    ROOMS("/rooms", "menu.rooms", MenuGroup.REFERENCE_DATA),
    TIME_SLOTS("/time-slots", "menu.timeSlots", MenuGroup.REFERENCE_DATA),
    TEACHERS("/teachers", "menu.teachers", MenuGroup.PEOPLE),
    STUDENTS("/students", "menu.students", MenuGroup.PEOPLE),
    LESSONS("/lessons", "menu.lessons", MenuGroup.SCHEDULE);

    private final String path;
    private final String messageKey;
    private final MenuGroup group;

    MenuSection(String path, String messageKey, MenuGroup group) {
        this.path       = path;
        this.messageKey = messageKey;
        this.group      = group;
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
     * Returns all sections grouped by {@link MenuGroup}. The groups keep the order of {@link MenuGroup},
     * and the sections keep the order of this enum.
     */
    public static Map<MenuGroup, List<MenuSection>> byGroup() {
        return Arrays.stream(values())
                .collect(Collectors.groupingBy(
                        MenuSection::getGroup,
                        () -> new EnumMap<>(MenuGroup.class),
                        Collectors.toList()));
    }

}
