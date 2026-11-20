package com.university_cms.dto.row.university;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StudentRowTest {

    @Test
    void groupDisplayName_shouldReturnFacultyShortNameAndGroupName_whenStudentIsInGroup() {

        StudentRow studentRow = new StudentRow(1L, "Olena", "Shevchenko", "olena@example.com", "FIT", "107", true);

        assertThat(studentRow.groupDisplayName()).isEqualTo("FIT-107");

    }

    @Test
    void groupDisplayName_shouldReturnNull_whenStudentHasNoGroup() {

        StudentRow studentRow = new StudentRow(1L, "Olena", "Shevchenko", "olena@example.com", null, null, true);

        assertThat(studentRow.groupDisplayName()).isNull();

    }

}
