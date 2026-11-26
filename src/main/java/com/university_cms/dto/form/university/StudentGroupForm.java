package com.university_cms.dto.form.university;

import jakarta.validation.constraints.NotNull;

/**
 * The form "assign a student to a group" on the list of students: the group that the user chose. The form "remove
 * from the group" sends the current group of the student in the same field.
 */
public class StudentGroupForm {

    @NotNull
    private Long groupId;

    public Long getGroupId() {
        return groupId;
    }

    public void setGroupId(Long groupId) {
        this.groupId = groupId;
    }

}
