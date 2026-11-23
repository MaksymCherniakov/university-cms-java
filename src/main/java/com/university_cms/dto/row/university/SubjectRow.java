package com.university_cms.dto.row.university;

/**
 * One row of the subject table: the subject and the name of its department (not the department id).
 */
public record SubjectRow(Long id, String code, String name, String departmentName) {
}
