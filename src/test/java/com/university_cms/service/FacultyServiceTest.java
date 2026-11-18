package com.university_cms.service;

import com.university_cms.dto.form.FacultyForm;
import com.university_cms.dto.row.FacultyRow;
import com.university_cms.model.Faculty;
import com.university_cms.repository.FacultyRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacultyServiceTest {

    private static final Long FACULTY_ID = 1L;

    private static final String FACULTY_NAME        = "fuculty";
    private static final String FACULTY_SHORT_NAME  = "FIT";

    @Mock
    private FacultyRepository facultyRepository;

    @InjectMocks
    private FacultyService facultyService;

    @Test
    void findAllRows_shouldTurnFacultiesIntoRows_whenFacultiesExist() {

        Faculty faculty = new Faculty();
        faculty.setName(FACULTY_NAME);
        faculty.setShortName(FACULTY_SHORT_NAME);

        when(facultyRepository.findAll(any(Sort.class))).thenReturn(List.of(faculty));

        assertThat(facultyService.findAllRows())
                .containsExactly(new FacultyRow(null, FACULTY_NAME, FACULTY_SHORT_NAME));

    }

    @Test
    void update_shouldChangeNameAndShortName_whenFacultyExists() {

        Faculty faculty = new Faculty();
        faculty.setName("Old name");
        faculty.setShortName("OLD");

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.of(faculty));

        Faculty updatedFaculty = facultyService.update(FACULTY_ID, facultyForm());

        assertThat(updatedFaculty.getName()).isEqualTo(FACULTY_NAME);
        assertThat(updatedFaculty.getShortName()).isEqualTo(FACULTY_SHORT_NAME);

    }

    @Test
    void update_shouldThrowEntityNotFoundException_whenFacultyDoesNotExist() {

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> facultyService.update(FACULTY_ID, facultyForm()))
                .isInstanceOf(EntityNotFoundException.class);

    }

    private static FacultyForm facultyForm() {

        FacultyForm form = new FacultyForm();

        form.setName(FACULTY_NAME);
        form.setShortName(FACULTY_SHORT_NAME);

        return form;

    }

}
