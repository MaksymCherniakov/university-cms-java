package com.university_cms.service;

import com.university_cms.dto.form.GroupForm;
import com.university_cms.dto.row.GroupRow;
import com.university_cms.model.Faculty;
import com.university_cms.model.Group;
import com.university_cms.repository.FacultyRepository;
import com.university_cms.repository.GroupRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
    void findAllRows_shouldReturnRowsFromRepository_whenGroupsExist() {

        List<GroupRow> rows = List.of(new GroupRow(1L, "FIT", GROUP_NAME, "Faculty of IT", 25L));

        when(groupRepository.findAllRows()).thenReturn(rows);

        assertThat(groupService.findAllRows()).isEqualTo(rows);

    }

    @Test
    void create_shouldSaveGroupWithFaculty_whenFacultyExists() {

        Faculty faculty = new Faculty();

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.of(faculty));
        when(groupRepository.save(any(Group.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Group group = groupService.create(groupForm());

        assertThat(group.getName()).isEqualTo(GROUP_NAME);
        assertThat(group.getFaculty()).isSameAs(faculty);

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenFacultyDoesNotExist() {

        when(facultyRepository.findById(FACULTY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.create(groupForm()))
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
