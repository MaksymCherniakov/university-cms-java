package com.university_cms.dto.row.university;

public record TeacherRow(Long id, String firstName, String lastName, String email, Long departmentId,
                         String departmentName, Boolean active) {
}
