package com.university_cms.service.university;

import com.university_cms.dto.form.university.FacultyForm;
import com.university_cms.dto.row.university.FacultyRow;
import com.university_cms.model.university.Faculty;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.service.mapper.university.FacultyMapperImpl;
import com.university_cms.service.mapper.university.FacultyMapper;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacultyServiceTest {

    private static final Long FACULTY_ID = 1L;

    private static final String FACULTY_NAME        = "fuculty";
    private static final String FACULTY_SHORT_NAME  = "FIT";

    @Mock
    private FacultyRepository facultyRepository;

    /** The real generated mapper, so the tests check that the form fields really get into the faculty. */
    @Spy
    private FacultyMapper facultyMapper = new FacultyMapperImpl();

    @InjectMocks
    private FacultyService facultyService;

    @Test
    void findAllRows_shouldTurnFacultiesIntoRows_whenFacultiesExist() {

        Faculty faculty = new Faculty(FACULTY_NAME, FACULTY_SHORT_NAME);

        when(facultyRepository.findAll(any(Sort.class))).thenReturn(List.of(faculty));

        assertThat(facultyService.findAllRows())
                .containsExactly(new FacultyRow(null, FACULTY_NAME, FACULTY_SHORT_NAME));

    }

    @Test
    void update_shouldChangeNameAndShortName_whenFacultyExists() {

        Faculty faculty = new Faculty("Old name", "OLD");

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.of(faculty));

        Faculty updatedFaculty = facultyService.update(FACULTY_ID, facultyForm());

        assertThat(updatedFaculty.getName()).isEqualTo(FACULTY_NAME);
        assertThat(updatedFaculty.getShortName()).isEqualTo(FACULTY_SHORT_NAME);

    }

    @Test
    void update_shouldThrowEntityNotFoundException_whenFacultyDoesNotExist() {

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.empty());

        FacultyForm form = facultyForm();

        assertThatThrownBy(() -> facultyService.update(FACULTY_ID, form))
                .isInstanceOf(EntityNotFoundException.class);

    }

    private static FacultyForm facultyForm() {

        FacultyForm form = new FacultyForm();

        form.setName(FACULTY_NAME);
        form.setShortName(FACULTY_SHORT_NAME);

        return form;

    }

}
