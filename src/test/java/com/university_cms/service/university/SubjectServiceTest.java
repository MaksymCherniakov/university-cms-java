package com.university_cms.service.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.row.university.PublicCourseRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.exception.university.SubjectInUseException;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Subject;
import com.university_cms.repository.schedule.LessonRepository;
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
import org.springframework.test.util.ReflectionTestUtils;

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

    private static final String DEPARTMENT_NAME          = "Software Engineering";
    private static final String PREVIOUS_DEPARTMENT_NAME = "Computer Science";
    private static final String FACULTY_NAME             = "Faculty of IT";
    private static final String FACULTY_SHORT_NAME       = "FIT";

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private LessonRepository lessonRepository;

    /** The real generated mapper, so the tests check that the form fields really get into the subject. */
    @Spy
    private SubjectMapper subjectMapper = new SubjectMapperImpl();

    @InjectMocks
    private SubjectService subjectService;

    @Test
    void findAllRows_shouldTurnSubjectsIntoRowsWithDepartmentIdAndName_whenSubjectsExist() {

        Department department = department(DEPARTMENT_NAME);
        ReflectionTestUtils.setField(department, "id", DEPARTMENT_ID);

        Subject subject = new Subject(SUBJECT_NAME, SUBJECT_CODE, department);

        when(subjectRepository.findAll(any(Sort.class))).thenReturn(List.of(subject));

        assertThat(subjectService.findAllRows())
                .containsExactly(new SubjectRow(null, SUBJECT_CODE, SUBJECT_NAME, DEPARTMENT_ID, DEPARTMENT_NAME));

    }

    @Test
    void findAllPublicCourses_shouldReturnOnlyCodeNameAndDepartmentName_whenSubjectsExist() {

        Subject subject = new Subject(SUBJECT_NAME, SUBJECT_CODE, department(DEPARTMENT_NAME));

        when(subjectRepository.findAll(any(Sort.class))).thenReturn(List.of(subject));

        assertThat(subjectService.findAllPublicCourses())
                .containsExactly(new PublicCourseRow(SUBJECT_CODE, SUBJECT_NAME, DEPARTMENT_NAME));

    }

    @Test
    void create_shouldSaveSubjectWithDepartment_whenDepartmentExists() {

        Department department = department(DEPARTMENT_NAME);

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

        Subject subject = new Subject("Old name", "OLD-1", department(PREVIOUS_DEPARTMENT_NAME));

        Department currentDepartment = department(DEPARTMENT_NAME);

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

    @Test
    void deleteById_shouldDeleteSubject_whenNoLessonUsesIt() {

        Subject subject = new Subject(SUBJECT_NAME, SUBJECT_CODE, department(DEPARTMENT_NAME));

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(lessonRepository.existsBySubjectId(SUBJECT_ID)).thenReturn(false);

        subjectService.deleteById(SUBJECT_ID);

        verify(subjectRepository).delete(subject);

    }

    @Test
    void deleteById_shouldThrowSubjectInUseExceptionAndDeleteNothing_whenLessonsUseSubject() {

        Subject subject = new Subject(SUBJECT_NAME, SUBJECT_CODE, department(DEPARTMENT_NAME));

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(lessonRepository.existsBySubjectId(SUBJECT_ID)).thenReturn(true);

        assertThatThrownBy(() -> subjectService.deleteById(SUBJECT_ID))
                .isInstanceOf(SubjectInUseException.class);

        verify(subjectRepository, never()).delete(any());

    }

    @Test
    void deleteById_shouldThrowEntityNotFoundExceptionAndDeleteNothing_whenSubjectDoesNotExist() {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subjectService.deleteById(SUBJECT_ID))
                .isInstanceOf(EntityNotFoundException.class);

        verify(subjectRepository, never()).delete(any());

    }

    private static Department department(String name) {
        return new Department(name, new Faculty(FACULTY_NAME, FACULTY_SHORT_NAME));
    }

    private static SubjectForm subjectForm() {

        SubjectForm form = new SubjectForm();
        form.setName(SUBJECT_NAME);
        form.setCode(SUBJECT_CODE);
        form.setDepartmentId(DEPARTMENT_ID);

        return form;

    }

}
