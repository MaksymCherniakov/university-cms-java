package com.university_cms.dto.form.university;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class GroupForm {

    @NotNull
    @Pattern(regexp = "^[1-6][0-9]{2}$")
    private String name;

    @NotNull
    private Long facultyId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(Long facultyId) {
        this.facultyId = facultyId;
    }

}
