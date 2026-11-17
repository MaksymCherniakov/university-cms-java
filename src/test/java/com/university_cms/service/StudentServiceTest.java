package com.university_cms.service;

import com.university_cms.dto.row.StudentRow;
import com.university_cms.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private StudentService studentService;

    @Test
    void findAllRows_shouldReturnRowsFromRepository_whenStudentsExist() {

        List<StudentRow> rows = List.of(
                new StudentRow(1L, "Olena", "Shevchenko", "olena.shevchenko@example.com", "FIT", "107", true));

        when(studentRepository.findAllRows()).thenReturn(rows);

        assertThat(studentService.findAllRows()).isEqualTo(rows);

    }

}
