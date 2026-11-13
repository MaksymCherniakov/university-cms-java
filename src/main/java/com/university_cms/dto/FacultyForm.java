package com.university_cms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class FacultyForm {

    @NotBlank
    @Size(max = 255)
    private String name;

    /** Used to show groups as "FIT-107" (rule 14). */
    @NotBlank
    @Size(max = 20)
    private String shortName;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName;
    }
}
