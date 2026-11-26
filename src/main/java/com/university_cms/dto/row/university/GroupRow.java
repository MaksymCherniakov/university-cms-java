package com.university_cms.dto.row.university;

public record GroupRow(Long id, Long facultyId, String facultyShortName, String name, String facultyName,
                       Long studentCount) {

    public String displayName() {
        return displayName(facultyShortName, name);
    }

    public static String displayName(String facultyShortName, String groupName) {
        return facultyShortName + "-" + groupName;
    }

}
