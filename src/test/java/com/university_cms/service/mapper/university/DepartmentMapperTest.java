package com.university_cms.service.mapper.university;

import com.university_cms.dto.form.university.DepartmentForm;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DepartmentMapperTest {

    private final DepartmentMapper departmentMapper = new DepartmentMapperImpl();

    private final Faculty previousFaculty = new Faculty("Faculty of Economics", "ECO");
    private final Faculty currentFaculty  = new Faculty("Faculty of Information Technology", "FIT");

    @Test
    void update_shouldCopyNameAndFaculty_whenAllFieldsAreGiven() {

        Department department = new Department("Old name", previousFaculty);

        DepartmentForm form = new DepartmentForm();
        form.setName("Software Engineering");

        departmentMapper.update(form, currentFaculty, department);

        assertThat(department.getName()).isEqualTo("Software Engineering");
        assertThat(department.getFaculty()).isSameAs(currentFaculty);

    }

    @Test
    void update_shouldKeepCurrentValues_whenFieldsAreNull() {

        Department department = new Department("Software Engineering", previousFaculty);

        departmentMapper.update(new DepartmentForm(), null, department);

        assertThat(department.getName()).isEqualTo("Software Engineering");
        assertThat(department.getFaculty()).isSameAs(previousFaculty);

    }

}
