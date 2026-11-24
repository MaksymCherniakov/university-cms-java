package com.university_cms.service.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.view.university.GroupDetails;
import com.university_cms.exception.university.GroupNameTakenException;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.university.Subject;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.GroupMapper;
import com.university_cms.service.mapper.university.GroupMapperImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The test data are the fields below. JUnit creates a new instance of the class for every test, so every test gets
 * new objects, and a test can change them (add a student to a group) without touching the other tests.
 */
@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    private final Faculty    faculty      = new Faculty("Faculty of IT", "FIT");
    private final Faculty    otherFaculty = new Faculty("Faculty of Economics", "ECO");
    private final Department department = new Department("Software Engineering", faculty);

    private final Group group107 = new Group("107", faculty);
    private final Group group207 = new Group("207", faculty);

    private final Student petrenkoIvan     = student("Ivan", "Petrenko");
    private final Student shevchenkoOlena  = student("Olena", "Shevchenko");

    private final Subject databases = new Subject("Databases", "DB-101", department);

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Spy
    private GroupMapper groupMapper = new GroupMapperImpl();

    @InjectMocks
    private GroupService groupService;

    @BeforeEach
    void setIds() {

        ReflectionTestUtils.setField(faculty, "id", 1L);
        ReflectionTestUtils.setField(otherFaculty, "id", 2L);
        ReflectionTestUtils.setField(group107, "id", 7L);
        ReflectionTestUtils.setField(group207, "id", 8L);

    }

    @Test
    void findAllRows_shouldCountStudentsOfEveryGroup_whenGroupsWithAndWithoutStudentsExist() {

        group107.addStudent(petrenkoIvan);
        group107.addStudent(shevchenkoOlena);

        when(groupRepository.findAll(any(Sort.class))).thenReturn(List.of(group107, group207));

        assertThat(groupService.findAllRows()).containsExactly(
                new GroupRow(group107.getId(), faculty.getId(), faculty.getShortName(), group107.getName(),
                        faculty.getName(), 2L),
                new GroupRow(group207.getId(), faculty.getId(), faculty.getShortName(), group207.getName(),
                        faculty.getName(), 0L));

    }

    @Test
    void create_shouldSaveGroupWithFaculty_whenFacultyExists() {

        when(facultyRepository.findById(faculty.getId())).thenReturn(Optional.of(faculty));
        when(groupRepository.save(any(Group.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Group createdGroup = groupService.create(groupForm());

        assertThat(createdGroup.getName()).isEqualTo(group107.getName());
        assertThat(createdGroup.getFaculty()).isSameAs(faculty);

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenFacultyDoesNotExist() {

        when(facultyRepository.findById(faculty.getId())).thenReturn(Optional.empty());

        GroupForm form = groupForm();

        assertThatThrownBy(() -> groupService.create(form))
                .isInstanceOf(EntityNotFoundException.class);

        verify(groupRepository, never()).save(any());

    }

    @Test
    void create_shouldThrowGroupNameTakenExceptionAndSaveNothing_whenFacultyAlreadyHasGroupWithThisName() {

        when(facultyRepository.findById(faculty.getId())).thenReturn(Optional.of(faculty));
        when(groupRepository.existsByFacultyIdAndName(faculty.getId(), group107.getName())).thenReturn(true);

        GroupForm form = groupForm();

        assertThatThrownBy(() -> groupService.create(form))
                .isInstanceOf(GroupNameTakenException.class);

        verify(groupRepository, never()).save(any());

    }

    @Test
    void update_shouldChangeNameAndFacultyAndKeepStudents_whenGroupExistsAndNameIsFree() {

        group107.addStudent(petrenkoIvan);

        GroupForm form = changedGroupForm();

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));
        when(facultyRepository.findById(otherFaculty.getId())).thenReturn(Optional.of(otherFaculty));
        when(groupRepository.existsByFacultyIdAndNameAndIdNot(otherFaculty.getId(), form.getName(),
                group107.getId())).thenReturn(false);

        Group updatedGroup = groupService.update(group107.getId(), form);

        assertThat(updatedGroup).isSameAs(group107);
        assertThat(updatedGroup.getName()).isEqualTo(form.getName());
        assertThat(updatedGroup.getFaculty()).isSameAs(otherFaculty);
        assertThat(updatedGroup.getStudents()).containsExactly(petrenkoIvan);

    }

    @Test
    void update_shouldCheckNameWithoutTheGroupItself_whenFormIsSavedWithoutChanges() {

        GroupForm form = groupForm();

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));
        when(facultyRepository.findById(faculty.getId())).thenReturn(Optional.of(faculty));

        Group updatedGroup = groupService.update(group107.getId(), form);

        assertThat(updatedGroup.getName()).isEqualTo(group107.getName());
        verify(groupRepository).existsByFacultyIdAndNameAndIdNot(faculty.getId(), group107.getName(),
                group107.getId());
        verify(groupRepository, never()).existsByFacultyIdAndName(any(), any());

    }

    @Test
    void update_shouldThrowGroupNameTakenExceptionAndChangeNothing_whenAnotherGroupOfFacultyHasThisName() {

        Long groupId = group107.getId();
        String previousName = group107.getName();
        GroupForm form = changedGroupForm();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(facultyRepository.findById(otherFaculty.getId())).thenReturn(Optional.of(otherFaculty));
        when(groupRepository.existsByFacultyIdAndNameAndIdNot(otherFaculty.getId(), form.getName(), groupId))
                .thenReturn(true);

        assertThatThrownBy(() -> groupService.update(groupId, form))
                .isInstanceOf(GroupNameTakenException.class);

        assertThat(group107.getName()).isEqualTo(previousName);
        assertThat(group107.getFaculty()).isSameAs(faculty);

    }

    @Test
    void update_shouldThrowEntityNotFoundException_whenGroupDoesNotExist() {

        Long groupId = group107.getId();
        GroupForm form = groupForm();

        when(groupRepository.findById(groupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.update(groupId, form))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void update_shouldThrowEntityNotFoundExceptionAndChangeNothing_whenFacultyDoesNotExist() {

        Long groupId = group107.getId();
        GroupForm form = changedGroupForm();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(facultyRepository.findById(otherFaculty.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.update(groupId, form))
                .isInstanceOf(EntityNotFoundException.class);

        assertThat(group107.getFaculty()).isSameAs(faculty);

    }

    @Test
    void findDetails_shouldReturnGroupWithStudentsAndSubjects_whenGroupExists() {

        group107.addStudent(shevchenkoOlena);

        when(groupRepository.findWithFacultyById(group107.getId())).thenReturn(Optional.of(group107));
        when(studentRepository.findAllByGroupIdWithUser(group107.getId())).thenReturn(List.of(shevchenkoOlena));
        when(subjectRepository.findAllByGroupId(group107.getId())).thenReturn(List.of(databases));

        GroupDetails details = groupService.findDetails(group107.getId());

        assertThat(details.id()).isEqualTo(group107.getId());
        assertThat(details.displayName()).isEqualTo(displayName(group107));
        assertThat(details.facultyName()).isEqualTo(faculty.getName());
        assertThat(details.studentCount()).isEqualTo(1);
        assertThat(details.students()).extracting(StudentRow::lastName, StudentRow::groupDisplayName)
                .containsExactly(tuple(shevchenkoOlena.getUser().getLastName(), displayName(group107)));
        assertThat(details.subjects()).extracting(SubjectRow::name, SubjectRow::departmentName)
                .containsExactly(tuple(databases.getName(), department.getName()));

    }

    @Test
    void findDetails_shouldReturnEmptyLists_whenGroupHasNoStudentsAndNoLessons() {

        when(groupRepository.findWithFacultyById(group107.getId())).thenReturn(Optional.of(group107));
        when(studentRepository.findAllByGroupIdWithUser(group107.getId())).thenReturn(List.of());
        when(subjectRepository.findAllByGroupId(group107.getId())).thenReturn(List.of());

        GroupDetails details = groupService.findDetails(group107.getId());

        assertThat(details.studentCount()).isZero();
        assertThat(details.students()).isEmpty();
        assertThat(details.subjects()).isEmpty();

    }

    @Test
    void findDetails_shouldThrowEntityNotFoundException_whenGroupDoesNotExist() {

        Long groupId = group107.getId();

        when(groupRepository.findWithFacultyById(groupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.findDetails(groupId))
                .isInstanceOf(EntityNotFoundException.class);

    }

    private GroupForm groupForm() {

        GroupForm form = new GroupForm();
        form.setName(group107.getName());
        form.setFacultyId(faculty.getId());

        return form;

    }

    private GroupForm changedGroupForm() {

        GroupForm form = new GroupForm();
        form.setName("208");
        form.setFacultyId(otherFaculty.getId());

        return form;

    }

    private static Student student(String firstName, String lastName) {

        String email = (firstName + "." + lastName + "@test.example").toLowerCase();

        return new Student(new User(firstName, lastName, email, "hash", new HashSet<>()));

    }

    private static String displayName(Group group) {
        return group.getFaculty().getShortName() + "-" + group.getName();
    }

}
