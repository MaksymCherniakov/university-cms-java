package com.university_cms.dto.form.university;

import jakarta.validation.constraints.NotNull;

/**
 * The form "add a student to the group": the student that the user chose in the list.
 */
public class GroupStudentForm {

    @NotNull
    private Long studentId;

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

}
