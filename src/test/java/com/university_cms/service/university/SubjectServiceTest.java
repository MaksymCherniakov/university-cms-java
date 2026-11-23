package com.university_cms.service.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Subject;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.SubjectMapperImpl;
import com.university_cms.service.mapper.university.SubjectMapper;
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
class SubjectServiceTest {

    private static final Long SUBJECT_ID    = 5L;
    private static final Long DEPARTMENT_ID = 1L;

    private static final String SUBJECT_NAME = "Databases";
    private static final String SUBJECT_CODE = "DB-101";

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    /** The real generated mapper, so the tests check that the form fields really get into the subject. */
    @Spy
    private SubjectMapper subjectMapper = new SubjectMapperImpl();

    @InjectMocks
    private SubjectService subjectService;

    @Test
    void findAllRows_shouldTurnSubjectsIntoRowsWithDepartmentName_whenSubjectsExist() {

        Department department = department("Software Engineering");

        Subject subject = new Subject(SUBJECT_NAME, SUBJECT_CODE, department);

        when(subjectRepository.findAll(any(Sort.class))).thenReturn(List.of(subject));

        assertThat(subjectService.findAllRows())
                .containsExactly(new SubjectRow(null, SUBJECT_CODE, SUBJECT_NAME, "Software Engineering"));

    }

    @Test
    void create_shouldSaveSubjectWithDepartment_whenDepartmentExists() {

        Department department = department("Software Engineering");

        when(departmentRepository.findById(DEPARTMENT_ID)).thenReturn(Optional.of(department));
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Subject subject = subjectService.create(subjectForm());

        assertThat(subject.getName()).isEqualTo(SUBJECT_NAME);
        assertThat(subject.getCode()).isEqualTo(SUBJECT_CODE);
        assertThat(subject.getDepartment()).isSameAs(department);

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenDepartmentDoesNotExist() {

        when(departmentRepository.findById(DEPARTMENT_ID)).thenReturn(Optional.empty());

        SubjectForm form = subjectForm();

        assertThatThrownBy(() -> subjectService.create(form))
                .isInstanceOf(EntityNotFoundException.class);

        verify(subjectRepository, never()).save(any());

    }

    @Test
    void update_shouldChangeFieldsAndDepartment_whenSubjectAndDepartmentExist() {

        Subject subject = new Subject("Old name", "OLD-1", department("Computer Science"));

        Department currentDepartment = department("Software Engineering");

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(departmentRepository.findById(DEPARTMENT_ID)).thenReturn(Optional.of(currentDepartment));

        Subject updatedSubject = subjectService.update(SUBJECT_ID, subjectForm());

        assertThat(updatedSubject.getName()).isEqualTo(SUBJECT_NAME);
        assertThat(updatedSubject.getCode()).isEqualTo(SUBJECT_CODE);
        assertThat(updatedSubject.getDepartment()).isSameAs(currentDepartment);

    }

    @Test
    void update_shouldThrowEntityNotFoundException_whenSubjectDoesNotExist() {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.empty());

        SubjectForm form = subjectForm();

        assertThatThrownBy(() -> subjectService.update(SUBJECT_ID, form))
                .isInstanceOf(EntityNotFoundException.class);

    }

    private static Department department(String name) {
        return new Department(name, new Faculty("Faculty of IT", "FIT"));
    }

    private static SubjectForm subjectForm() {

        SubjectForm form = new SubjectForm();
        form.setName(SUBJECT_NAME);
        form.setCode(SUBJECT_CODE);
        form.setDepartmentId(DEPARTMENT_ID);

        return form;

    }

}
