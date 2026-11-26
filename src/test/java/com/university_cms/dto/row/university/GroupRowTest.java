package com.university_cms.dto.row.university;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GroupRowTest {

    @Test
    void displayName_shouldJoinFacultyShortNameAndGroupNameWithDash_whenBothAreGiven() {

        GroupRow groupRow = new GroupRow(1L, 10L, "FIT", "107", "Faculty of Information Technology", 25L);

        assertThat(groupRow.displayName()).isEqualTo("FIT-107");

    }

}
