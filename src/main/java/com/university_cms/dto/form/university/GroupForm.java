package com.university_cms.dto.form.university;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class GroupForm {

    /** Three digits, the first one is the year of study (1-6). */
    @NotBlank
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
