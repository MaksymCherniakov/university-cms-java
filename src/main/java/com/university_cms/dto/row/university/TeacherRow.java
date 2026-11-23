package com.university_cms.dto.row.university;

/**
 * One row of the teacher table: the name and email come from the user account, the department is shown by its name.
 */
public record TeacherRow(Long id, String firstName, String lastName, String email, String departmentName, Boolean active) {
}
