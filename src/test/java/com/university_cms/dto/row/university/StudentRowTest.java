package com.university_cms.dto.row.university;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StudentRowTest {

    private static final StudentRow STUDENT_IN_GROUP =
            new StudentRow(1L, "Olena", "Shevchenko", "olena.shevchenko@example.com", 5L, "FIT", "107", true);

    private static final StudentRow STUDENT_WITHOUT_GROUP =
            new StudentRow(2L, "Petro", "Bondar", "petro.bondar@example.com", null, null, null, true);

    @Test
    void groupDisplayName_shouldReturnFacultyShortNameAndGroupName_whenStudentIsInGroup() {

        String expected = STUDENT_IN_GROUP.facultyShortName() + "-" + STUDENT_IN_GROUP.groupName();

        assertThat(STUDENT_IN_GROUP.groupDisplayName()).isEqualTo(expected);

    }

    @Test
    void groupDisplayName_shouldReturnNull_whenStudentHasNoGroup() {
        assertThat(STUDENT_WITHOUT_GROUP.groupDisplayName()).isNull();
    }

}
