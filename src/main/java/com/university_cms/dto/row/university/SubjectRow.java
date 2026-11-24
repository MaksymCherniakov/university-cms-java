package com.university_cms.dto.row.university;

/**
 * One row of the subject table: the subject and its department. The id of the department is for the edit window,
 * which selects the department of the subject; the table shows the name of the department.
 */
public record SubjectRow(Long id, String code, String name, Long departmentId, String departmentName) {
}
