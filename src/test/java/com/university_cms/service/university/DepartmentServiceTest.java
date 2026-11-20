package com.university_cms.service.university;

import com.university_cms.dto.form.university.DepartmentForm;
import com.university_cms.dto.row.university.DepartmentRow;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.service.mapper.university.DepartmentMapperImpl;
import com.university_cms.service.mapper.university.DepartmentMapper;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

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

    /** The real generated mapper, so the tests check that the form fields really get into the department. */
    @Spy
    private DepartmentMapper departmentMapper = new DepartmentMapperImpl();

    @InjectMocks
    private DepartmentService departmentService;

    @Test
    void findAllRows_shouldTurnDepartmentsIntoRowsWithFacultyName_whenDepartmentsExist() {

        Faculty faculty = new Faculty("Faculty of IT", "FIT");

        Department department = new Department(DEPARTMENT_NAME, faculty);

        when(departmentRepository.findAll(any(Sort.class))).thenReturn(List.of(department));

        assertThat(departmentService.findAllRows())
                .containsExactly(new DepartmentRow(null, DEPARTMENT_NAME, "Faculty of IT"));

    }

    @Test
    void create_shouldSaveDepartmentWithFaculty_whenFacultyExists() {

        Faculty faculty = new Faculty("Faculty of IT", "FIT");

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.of(faculty));
        when(departmentRepository.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Department department = departmentService.create(departmentForm());

        assertThat(department.getName()).isEqualTo(DEPARTMENT_NAME);
        assertThat(department.getFaculty()).isSameAs(faculty);

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenFacultyDoesNotExist() {

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.empty());

        DepartmentForm form = departmentForm();

        assertThatThrownBy(() -> departmentService.create(form))
                .isInstanceOf(EntityNotFoundException.class);

        verify(departmentRepository, never()).save(any());

    }

    @Test
    void update_shouldChangeNameAndFaculty_whenDepartmentAndFacultyExist() {

        Faculty previousFaculty = new Faculty("Faculty of Economics", "FE");
        Department department = new Department("Old name", previousFaculty);

        Faculty currentFaculty = new Faculty("Faculty of IT", "FIT");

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
