package com.university_cms.dto.row.university;

/**
 * One row of the group table: the group, its faculty and how many students it has.
 */
public record GroupRow(Long id, String facultyShortName, String name, String facultyName, Long studentCount) {

    /**
     * The group as it is shown everywhere in the application: "short faculty name-group name", e.g. "FIT-107".
     */
    public String displayName() {
        return displayName(facultyShortName, name);
    }

    public static String displayName(String facultyShortName, String groupName) {
        return facultyShortName + "-" + groupName;
    }

}
