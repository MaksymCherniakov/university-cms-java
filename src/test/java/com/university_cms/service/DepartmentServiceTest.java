package com.university_cms.service;

import com.university_cms.dto.form.DepartmentForm;
import com.university_cms.dto.row.DepartmentRow;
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

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    private static final Long DEPARTMENT_ID = 5L;
    private static final Long FACULTY_ID    = 1L;

    private static final String DEPARTMENT_NAME = "Software Engineering";

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @InjectMocks
    private DepartmentService departmentService;

    @Test
    void findAllRows_shouldReturnRowsFromRepository_whenDepartmentsExist() {

        List<DepartmentRow> rows = List.of(new DepartmentRow(DEPARTMENT_ID, DEPARTMENT_NAME, "Faculty of IT"));

        when(departmentRepository.findAllRows()).thenReturn(rows);

        assertThat(departmentService.findAllRows()).isEqualTo(rows);

    }

    @Test
    void create_shouldSaveDepartmentWithFaculty_whenFacultyExists() {

        Faculty faculty = new Faculty();

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.of(faculty));
        when(departmentRepository.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Department department = departmentService.create(departmentForm());

        assertThat(department.getName()).isEqualTo(DEPARTMENT_NAME);
        assertThat(department.getFaculty()).isSameAs(faculty);

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenFacultyDoesNotExist() {

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departmentService.create(departmentForm()))
                .isInstanceOf(EntityNotFoundException.class);

        verify(departmentRepository, never()).save(any());

    }

    @Test
    void update_shouldChangeNameAndFaculty_whenDepartmentAndFacultyExist() {

        Department department = new Department();
        department.setName("Old name");

        Faculty currentFaculty = new Faculty();

        when(departmentRepository.findById(DEPARTMENT_ID)).thenReturn(Optional.of(department));
        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.of(currentFaculty));

        Department updatedDepartment = departmentService.update(DEPARTMENT_ID, departmentForm());

        assertThat(updatedDepartment.getName()).isEqualTo(DEPARTMENT_NAME);
        assertThat(updatedDepartment.getFaculty()).isSameAs(currentFaculty);

    }

    private static DepartmentForm departmentForm() {

        DepartmentForm form = new DepartmentForm();
        form.setName(DEPARTMENT_NAME);
        form.setFacultyId(FACULTY_ID);

        return form;

    }

}
