package com.university_cms.service;

import com.university_cms.dto.row.TeacherRow;
import com.university_cms.repository.TeacherRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherServiceTest {

    @Mock
    private TeacherRepository teacherRepository;

    @InjectMocks
    private TeacherService teacherService;

    @Test
    void findAllRows_shouldReturnRowsFromRepository_whenTeachersExist() {

        List<TeacherRow> rows = List.of(
                new TeacherRow(1L, "Ivan", "Petrenko", "ivan.petrenko@example.com", "Software Engineering", true));

        when(teacherRepository.findAllRows()).thenReturn(rows);

        assertThat(teacherService.findAllRows()).isEqualTo(rows);

    }

}
