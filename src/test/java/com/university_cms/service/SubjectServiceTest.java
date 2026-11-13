package com.university_cms.service;

import com.university_cms.dto.SubjectForm;
import com.university_cms.model.Department;
import com.university_cms.model.Subject;
import com.university_cms.repository.DepartmentRepository;
import com.university_cms.repository.SubjectRepository;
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
class SubjectServiceTest {

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private SubjectService subjectService;

    @Test
    void create_savesSubjectWithDepartment_whenDepartmentExists() {
        Department department = new Department();
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Subject subject = subjectService.create(subjectForm(1L));

        assertThat(subject.getName()).isEqualTo("Databases");
        assertThat(subject.getCode()).isEqualTo("DB-101");
        assertThat(subject.getDepartment()).isSameAs(department);
    }

    @Test
    void create_throwsEntityNotFoundException_andSavesNothing_whenDepartmentDoesNotExist() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subjectService.create(subjectForm(1L)))
                .isInstanceOf(EntityNotFoundException.class);
        verify(subjectRepository, never()).save(any());
    }

    private static SubjectForm subjectForm(Long departmentId) {
        SubjectForm form = new SubjectForm();
        form.setName("Databases");
        form.setCode("DB-101");
        form.setDepartmentId(departmentId);
        return form;
    }
}
