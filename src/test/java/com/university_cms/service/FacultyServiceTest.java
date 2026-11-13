package com.university_cms.service;

import com.university_cms.dto.FacultyForm;
import com.university_cms.model.Faculty;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacultyServiceTest {

    @Mock
    private FacultyRepository facultyRepository;

    @InjectMocks
    private FacultyService facultyService;

    @Test
    void update_changesNameAndShortName_whenFacultyExists() {
        Faculty faculty = new Faculty();
        faculty.setName("Old name");
        faculty.setShortName("OLD");
        when(facultyRepository.findById(1L)).thenReturn(Optional.of(faculty));

        Faculty updatedFaculty = facultyService.update(1L, facultyForm("Information Technologies", "FIT"));

        assertThat(updatedFaculty.getName()).isEqualTo("Information Technologies");
        assertThat(updatedFaculty.getShortName()).isEqualTo("FIT");
    }

    @Test
    void update_throwsEntityNotFoundException_whenFacultyDoesNotExist() {
        when(facultyRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> facultyService.update(1L, facultyForm("Information Technologies", "FIT")))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private static FacultyForm facultyForm(String name, String shortName) {
        FacultyForm form = new FacultyForm();
        form.setName(name);
        form.setShortName(shortName);
        return form;
    }
}
