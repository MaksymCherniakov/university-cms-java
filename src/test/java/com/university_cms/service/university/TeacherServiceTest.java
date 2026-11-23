package com.university_cms.service.university;

import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.TeacherRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherServiceTest {

    @Mock
    private TeacherRepository teacherRepository;

    @InjectMocks
    private TeacherService teacherService;

    @Test
    void findAllRows_shouldTakeNameEmailStatusAndDepartmentFromLinkedRecords_whenTeachersExist() {

        User user = new User("Ivan", "Petrenko", "ivan.petrenko@example.com", "hash", new HashSet<>());
        user.setActive(false);

        Department department = new Department("Software Engineering", new Faculty("Faculty of IT", "FIT"));

        Teacher teacher = new Teacher(user, department);

        when(teacherRepository.findAll(any(Sort.class))).thenReturn(List.of(teacher));

        assertThat(teacherService.findAllRows()).containsExactly(
                new TeacherRow(null, "Ivan", "Petrenko", "ivan.petrenko@example.com", "Software Engineering", false));

    }

}
