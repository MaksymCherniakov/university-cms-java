package com.university_cms.service;

import com.university_cms.dto.row.StudentRow;
import com.university_cms.model.Faculty;
import com.university_cms.model.Group;
import com.university_cms.model.Student;
import com.university_cms.model.User;
import com.university_cms.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private StudentService studentService;

    @Test
    void findAllRows_shouldTakeNameEmailStatusAndGroupFromLinkedRecords_whenStudentIsInGroup() {

        Faculty faculty = new Faculty();
        faculty.setShortName("FIT");

        Group group = new Group();
        group.setName("107");
        group.setFaculty(faculty);

        Student student = student("Olena", "Shevchenko", "olena.shevchenko@example.com", true);
        group.addStudent(student);

        when(studentRepository.findAll(any(Sort.class))).thenReturn(List.of(student));

        assertThat(studentService.findAllRows()).containsExactly(
                new StudentRow(null, "Olena", "Shevchenko", "olena.shevchenko@example.com", "FIT", "107", true));

    }

    @Test
    void findAllRows_shouldLeaveGroupEmpty_whenStudentHasNoGroup() {

        Student student = student("Ihor", "Tymoshenko", "ihor.tymoshenko@example.com", false);

        when(studentRepository.findAll(any(Sort.class))).thenReturn(List.of(student));

        assertThat(studentService.findAllRows()).containsExactly(
                new StudentRow(null, "Ihor", "Tymoshenko", "ihor.tymoshenko@example.com", null, null, false));

    }

    private static Student student(String firstName, String lastName, String email, boolean active) {

        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setActive(active);

        Student student = new Student();
        student.setUser(user);

        return student;

    }

}
