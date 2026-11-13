package com.university_cms.service;

import com.university_cms.dto.DepartmentForm;
import com.university_cms.model.Department;
import com.university_cms.model.Faculty;
import com.university_cms.repository.DepartmentRepository;
import com.university_cms.repository.FacultyRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @InjectMocks
    private DepartmentService departmentService;

    @Test
    void create_savesDepartmentWithFaculty_whenFacultyExists() {
        Faculty faculty = new Faculty();
        when(facultyRepository.findById(1L)).thenReturn(Optional.of(faculty));
        when(departmentRepository.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Department department = departmentService.create(departmentForm("Software Engineering", 1L));

        assertThat(department.getName()).isEqualTo("Software Engineering");
        assertThat(department.getFaculty()).isSameAs(faculty);
    }

    @Test
    void create_throwsEntityNotFoundException_andSavesNothing_whenFacultyDoesNotExist() {
        when(facultyRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departmentService.create(departmentForm("Software Engineering", 1L)))
                .isInstanceOf(EntityNotFoundException.class);
        verify(departmentRepository, never()).save(any());
    }

    @Test
    void update_changesNameAndFaculty_whenBothExist() {
        Department department = new Department();
        department.setName("Old name");
        Faculty currentFaculty = new Faculty();
        when(departmentRepository.findById(5L)).thenReturn(Optional.of(department));
        when(facultyRepository.findById(2L)).thenReturn(Optional.of(currentFaculty));

        Department updatedDepartment = departmentService.update(5L, departmentForm("Applied Mathematics", 2L));

        assertThat(updatedDepartment.getName()).isEqualTo("Applied Mathematics");
        assertThat(updatedDepartment.getFaculty()).isSameAs(currentFaculty);
    }

    private static DepartmentForm departmentForm(String name, Long facultyId) {
        DepartmentForm form = new DepartmentForm();
        form.setName(name);
        form.setFacultyId(facultyId);
        return form;
    }
}
