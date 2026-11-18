package com.university_cms.service;

import com.university_cms.dto.row.TeacherRow;
import com.university_cms.model.Department;
import com.university_cms.model.Teacher;
import com.university_cms.model.User;
import com.university_cms.repository.TeacherRepository;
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
class TeacherServiceTest {

    @Mock
    private TeacherRepository teacherRepository;

    @InjectMocks
    private TeacherService teacherService;

    @Test
    void findAllRows_shouldTakeNameEmailStatusAndDepartmentFromLinkedRecords_whenTeachersExist() {

        User user = new User();
        user.setFirstName("Ivan");
        user.setLastName("Petrenko");
        user.setEmail("ivan.petrenko@example.com");
        user.setActive(false);

        Department department = new Department();
        department.setName("Software Engineering");

        Teacher teacher = new Teacher();
        teacher.setUser(user);
        teacher.setDepartment(department);

        when(teacherRepository.findAll(any(Sort.class))).thenReturn(List.of(teacher));

        assertThat(teacherService.findAllRows()).containsExactly(
                new TeacherRow(null, "Ivan", "Petrenko", "ivan.petrenko@example.com", "Software Engineering", false));

    }

}
