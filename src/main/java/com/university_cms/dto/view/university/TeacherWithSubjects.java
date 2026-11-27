package com.university_cms.dto.view.university;

import com.university_cms.dto.row.university.SubjectRow;

import java.util.List;

public record TeacherWithSubjects(Long id, String firstName, String lastName, String email, String departmentName,
                                  Boolean active, List<SubjectRow> subjects) {
}
