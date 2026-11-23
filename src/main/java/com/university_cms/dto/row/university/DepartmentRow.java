package com.university_cms.dto.row.university;

/**
 * One row of the department table: the department and the name of its faculty (not the faculty id).
 */
public record DepartmentRow(Long id, String name, String facultyName) {
}
