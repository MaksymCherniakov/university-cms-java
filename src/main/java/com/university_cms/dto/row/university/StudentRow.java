package com.university_cms.dto.row.university;

/**
 * One row of the student table: the name and email come from the user account.
 * A student may have no group yet, then facultyShortName and groupName are null.
 */
public record StudentRow(Long id, String firstName, String lastName, String email, String facultyShortName,
                         String groupName, Boolean active) {

    /**
     * The group of the student in the format "FIT-107", or null when the student is not in a group.
     */
    public String groupDisplayName() {
        if (groupName == null) {
            return null;
        }
        return GroupRow.displayName(facultyShortName, groupName);
    }

}
