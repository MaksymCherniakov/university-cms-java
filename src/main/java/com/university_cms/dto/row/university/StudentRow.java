package com.university_cms.dto.row.university;

/**
 * One row of the student table: the name and email come from the user account.
 * A student may have no group yet, then groupId, facultyShortName and groupName are null.
 */
public record StudentRow(Long id, String firstName, String lastName, String email, Long groupId,
                         String facultyShortName, String groupName, Boolean active) {

    public String groupDisplayName() {
        return groupName == null ? null : GroupRow.displayName(facultyShortName, groupName);
    }

}
