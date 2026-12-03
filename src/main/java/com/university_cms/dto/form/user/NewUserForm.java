package com.university_cms.dto.form.user;

import com.university_cms.model.enums.RoleName;
import jakarta.validation.constraints.NotNull;

public class NewUserForm extends UserDataForm {

    @NotNull
    private RoleName role;

    public RoleName getRole() {
        return role;
    }

    public void setRole(RoleName role) {
        this.role = role;
    }
}
