package com.university_cms.service;

import com.university_cms.dto.GroupForm;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @InjectMocks
    private GroupService groupService;

    @Test
    void create_savesGroupWithFaculty_whenFacultyExists() {
        Faculty faculty = new Faculty();
        when(facultyRepository.findById(1L)).thenReturn(Optional.of(faculty));
        when(groupRepository.save(any(Group.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Group group = groupService.create(groupForm("107", 1L));

        assertThat(group.getName()).isEqualTo("107");
        assertThat(group.getFaculty()).isSameAs(faculty);
    }

    @Test
    void create_throwsEntityNotFoundException_andSavesNothing_whenFacultyDoesNotExist() {
        when(facultyRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.create(groupForm("107", 1L)))
                .isInstanceOf(EntityNotFoundException.class);
        verify(groupRepository, never()).save(any());
    }

    private static GroupForm groupForm(String name, Long facultyId) {
        GroupForm form = new GroupForm();
        form.setName(name);
        form.setFacultyId(facultyId);
        return form;
    }
}
