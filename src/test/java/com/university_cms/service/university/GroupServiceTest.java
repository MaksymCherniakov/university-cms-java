package com.university_cms.service.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.repository.university.GroupRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    private static final Long FACULTY_ID = 1L;

    private static final String GROUP_NAME = "107";

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @InjectMocks
    private GroupService groupService;

    @Test
    void findAllRows_shouldCountStudentsOfEveryGroup_whenGroupsWithAndWithoutStudentsExist() {

        Faculty faculty = new Faculty("Faculty of IT", "FIT");

        Group groupWithStudents = new Group(GROUP_NAME, faculty);
        groupWithStudents.addStudent(student("Ivan", "Petrenko"));
        groupWithStudents.addStudent(student("Olena", "Shevchenko"));

        Group emptyGroup = new Group("207", faculty);

        when(groupRepository.findAll(any(Sort.class))).thenReturn(List.of(groupWithStudents, emptyGroup));

        assertThat(groupService.findAllRows()).containsExactly(
                new GroupRow(null, "FIT", GROUP_NAME, "Faculty of IT", 2L),
                new GroupRow(null, "FIT", "207", "Faculty of IT", 0L));

    }

    private static Student student(String firstName, String lastName) {
        return new Student(new User(firstName, lastName, firstName + "@test.example", "hash", new HashSet<>()));
    }

    @Test
    void create_shouldSaveGroupWithFaculty_whenFacultyExists() {

        Faculty faculty = new Faculty("Faculty of IT", "FIT");

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.of(faculty));
        when(groupRepository.save(any(Group.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Group group = groupService.create(groupForm());

        assertThat(group.getName()).isEqualTo(GROUP_NAME);
        assertThat(group.getFaculty()).isSameAs(faculty);

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenFacultyDoesNotExist() {

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.empty());

        GroupForm form = groupForm();

        assertThatThrownBy(() -> groupService.create(form))
                .isInstanceOf(EntityNotFoundException.class);

        verify(groupRepository, never()).save(any());

    }

    private static GroupForm groupForm() {

        GroupForm form = new GroupForm();
        form.setName(GROUP_NAME);
        form.setFacultyId(FACULTY_ID);

        return form;

    }

}
