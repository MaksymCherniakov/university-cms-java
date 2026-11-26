package com.university_cms.service.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.row.university.GroupOption;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.view.university.GroupDetails;
import com.university_cms.exception.university.GroupHasLessonsException;
import com.university_cms.exception.university.GroupHasStudentsException;
import com.university_cms.exception.university.GroupNameTakenException;
import com.university_cms.exception.university.StudentInactiveException;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.university.Subject;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.GroupMapper;
import com.university_cms.service.mapper.university.GroupMapperImpl;
import jakarta.persistence.EntityNotFoundException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The test data are the fields below. JUnit creates a new instance of the class for every test, so every test gets
 * new objects, and a test can change them (add a student to a group) without touching the other tests.
 */
@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    private final String nameConstraint  = "uq_student_groups_faculty_name";
    private final String otherConstraint = "fk_students_group";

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

    @Mock
    private LessonRepository lessonRepository;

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
        ReflectionTestUtils.setField(petrenkoIvan, "id", 10L);
        ReflectionTestUtils.setField(shevchenkoOlena, "id", 11L);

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
    void findAllOptions_shouldShowGroupsWithShortNameOfFacultySortedByFacultyAndName_whenGroupsExist() {

        when(groupRepository.findAllWithFacultyBy(Sort.by("faculty.shortName", "name")))
                .thenReturn(List.of(group107, group207));

        assertThat(groupService.findAllOptions()).containsExactly(
                new GroupOption(group107.getId(), faculty.getShortName() + "-" + group107.getName()),
                new GroupOption(group207.getId(), faculty.getShortName() + "-" + group207.getName()));

    }

    @Test
    void create_shouldSaveGroupWithFaculty_whenFacultyExists() {

        when(facultyRepository.findById(faculty.getId())).thenReturn(Optional.of(faculty));
        when(groupRepository.saveAndFlush(any(Group.class))).thenAnswer(invocation -> invocation.getArgument(0));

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

        verify(groupRepository, never()).saveAndFlush(any());

    }

    /** The service does not ask the database before saving: the unique constraint answers, and the error is converted. */
    @Test
    void create_shouldThrowGroupNameTakenException_whenDatabaseRejectsDuplicateNameOfFaculty() {

        DataIntegrityViolationException duplicate = nameConstraintViolation();

        when(facultyRepository.findById(faculty.getId())).thenReturn(Optional.of(faculty));
        when(groupRepository.saveAndFlush(any(Group.class))).thenThrow(duplicate);

        GroupForm form = groupForm();

        assertThatThrownBy(() -> groupService.create(form))
                .isInstanceOf(GroupNameTakenException.class)
                .hasCause(duplicate);

    }

    @Test
    void create_shouldRethrowDatabaseError_whenAnotherConstraintIsViolated() {

        DataIntegrityViolationException otherViolation = otherConstraintViolation();

        when(facultyRepository.findById(faculty.getId())).thenReturn(Optional.of(faculty));
        when(groupRepository.saveAndFlush(any(Group.class))).thenThrow(otherViolation);

        GroupForm form = groupForm();

        assertThatThrownBy(() -> groupService.create(form))
                .isSameAs(otherViolation);

    }

    @Test
    void update_shouldChangeNameAndFacultyAndKeepStudents_whenGroupExistsAndNameIsFree() {

        group107.addStudent(petrenkoIvan);

        GroupForm form = changedGroupForm();

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));
        when(facultyRepository.findById(otherFaculty.getId())).thenReturn(Optional.of(otherFaculty));

        Group updatedGroup = groupService.update(group107.getId(), form);

        assertThat(updatedGroup).isSameAs(group107);
        assertThat(updatedGroup.getName()).isEqualTo(form.getName());
        assertThat(updatedGroup.getFaculty()).isSameAs(otherFaculty);
        assertThat(updatedGroup.getStudents()).containsExactly(petrenkoIvan);

    }

    /** The changes go to the database at the commit, so the service flushes them to get the database error now. */
    @Test
    void update_shouldFlushChanges_whenFormIsSavedWithoutChanges() {

        GroupForm form = groupForm();

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));
        when(facultyRepository.findById(faculty.getId())).thenReturn(Optional.of(faculty));

        Group updatedGroup = groupService.update(group107.getId(), form);

        assertThat(updatedGroup.getName()).isEqualTo(group107.getName());
        verify(groupRepository).flush();

    }

    @Test
    void update_shouldThrowGroupNameTakenException_whenDatabaseRejectsDuplicateNameOfFaculty() {

        Long groupId = group107.getId();
        GroupForm form = changedGroupForm();
        DataIntegrityViolationException duplicate = nameConstraintViolation();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(facultyRepository.findById(otherFaculty.getId())).thenReturn(Optional.of(otherFaculty));
        doThrow(duplicate).when(groupRepository).flush();

        assertThatThrownBy(() -> groupService.update(groupId, form))
                .isInstanceOf(GroupNameTakenException.class)
                .hasCause(duplicate);

    }

    @Test
    void update_shouldRethrowDatabaseError_whenAnotherConstraintIsViolated() {

        Long groupId = group107.getId();
        GroupForm form = changedGroupForm();
        DataIntegrityViolationException otherViolation = otherConstraintViolation();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(facultyRepository.findById(otherFaculty.getId())).thenReturn(Optional.of(otherFaculty));
        doThrow(otherViolation).when(groupRepository).flush();

        assertThatThrownBy(() -> groupService.update(groupId, form))
                .isSameAs(otherViolation);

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
    void findStudentCandidates_shouldReturnRowsWithGroupOfStudent_whenStudentsAreInOtherGroupsOrWithoutGroup() {

        group207.addStudent(petrenkoIvan);

        when(studentRepository.findAllActiveNotInGroup(group107.getId()))
                .thenReturn(List.of(petrenkoIvan, shevchenkoOlena));

        assertThat(groupService.findStudentCandidates(group107.getId()))
                .extracting(StudentRow::lastName, StudentRow::groupDisplayName)
                .containsExactly(
                        tuple(petrenkoIvan.getUser().getLastName(), displayName(group207)),
                        tuple(shevchenkoOlena.getUser().getLastName(), null));

    }

    @Test
    void addStudent_shouldPutStudentIntoGroup_whenStudentHasNoGroup() {

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));
        when(studentRepository.findWithUserAndGroupById(petrenkoIvan.getId())).thenReturn(Optional.of(petrenkoIvan));

        groupService.addStudent(group107.getId(), petrenkoIvan.getId());

        assertThat(petrenkoIvan.getGroup()).isSameAs(group107);
        assertThat(group107.getStudents()).containsExactly(petrenkoIvan);

    }

    @Test
    void addStudent_shouldMoveStudentFromPreviousGroup_whenStudentIsInAnotherGroup() {

        group207.addStudent(petrenkoIvan);

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));
        when(studentRepository.findWithUserAndGroupById(petrenkoIvan.getId())).thenReturn(Optional.of(petrenkoIvan));

        groupService.addStudent(group107.getId(), petrenkoIvan.getId());

        assertThat(petrenkoIvan.getGroup()).isSameAs(group107);
        assertThat(group107.getStudents()).containsExactly(petrenkoIvan);
        assertThat(group207.getStudents()).isEmpty();

    }

    @Test
    void addStudent_shouldKeepStudentOnceInGroup_whenStudentIsAlreadyInThisGroup() {

        group107.addStudent(petrenkoIvan);

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));
        when(studentRepository.findWithUserAndGroupById(petrenkoIvan.getId())).thenReturn(Optional.of(petrenkoIvan));

        groupService.addStudent(group107.getId(), petrenkoIvan.getId());

        assertThat(group107.getStudents()).containsExactly(petrenkoIvan);

    }

    @Test
    void addStudent_shouldThrowStudentInactiveExceptionAndChangeNothing_whenStudentIsDeactivated() {

        petrenkoIvan.getUser().setActive(false);
        group207.addStudent(petrenkoIvan);

        Long groupId = group107.getId();
        Long studentId = petrenkoIvan.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.of(petrenkoIvan));

        assertThatThrownBy(() -> groupService.addStudent(groupId, studentId))
                .isInstanceOf(StudentInactiveException.class);

        assertThat(petrenkoIvan.getGroup()).isSameAs(group207);
        assertThat(group107.getStudents()).isEmpty();

    }

    @Test
    void addStudent_shouldThrowEntityNotFoundException_whenGroupDoesNotExist() {

        Long groupId = group107.getId();
        Long studentId = petrenkoIvan.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.addStudent(groupId, studentId))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void addStudent_shouldThrowEntityNotFoundException_whenStudentDoesNotExist() {

        Long groupId = group107.getId();
        Long studentId = petrenkoIvan.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.addStudent(groupId, studentId))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void removeStudent_shouldLeaveStudentWithoutGroup_whenStudentIsInThisGroup() {

        group107.addStudent(petrenkoIvan);
        group107.addStudent(shevchenkoOlena);

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));
        when(studentRepository.findWithUserAndGroupById(petrenkoIvan.getId())).thenReturn(Optional.of(petrenkoIvan));

        groupService.removeStudent(group107.getId(), petrenkoIvan.getId());

        assertThat(petrenkoIvan.getGroup()).isNull();
        assertThat(group107.getStudents()).containsExactly(shevchenkoOlena);

    }

    @Test
    void removeStudent_shouldThrowEntityNotFoundExceptionAndChangeNothing_whenStudentIsInAnotherGroup() {

        group207.addStudent(petrenkoIvan);

        Long groupId = group107.getId();
        Long studentId = petrenkoIvan.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.of(petrenkoIvan));

        assertThatThrownBy(() -> groupService.removeStudent(groupId, studentId))
                .isInstanceOf(EntityNotFoundException.class);

        assertThat(petrenkoIvan.getGroup()).isSameAs(group207);

    }

    @Test
    void removeStudent_shouldThrowEntityNotFoundException_whenStudentHasNoGroup() {

        Long groupId = group107.getId();
        Long studentId = petrenkoIvan.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(studentRepository.findWithUserAndGroupById(studentId)).thenReturn(Optional.of(petrenkoIvan));

        assertThatThrownBy(() -> groupService.removeStudent(groupId, studentId))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void removeStudent_shouldThrowEntityNotFoundException_whenGroupDoesNotExist() {

        Long groupId = group107.getId();
        Long studentId = petrenkoIvan.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.removeStudent(groupId, studentId))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void deleteById_shouldDeleteGroup_whenGroupHasNoLessonsAndNoStudents() {

        when(groupRepository.findById(group107.getId())).thenReturn(Optional.of(group107));

        groupService.deleteById(group107.getId());

        verify(groupRepository).delete(group107);

    }

    @Test
    void deleteById_shouldThrowGroupHasLessonsExceptionAndDeleteNothing_whenGroupHasLessons() {

        Long groupId = group107.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(lessonRepository.existsByGroupId(groupId)).thenReturn(true);

        assertThatThrownBy(() -> groupService.deleteById(groupId))
                .isInstanceOf(GroupHasLessonsException.class);

        verify(groupRepository, never()).delete(any());

    }

    @Test
    void deleteById_shouldThrowGroupHasStudentsExceptionAndDeleteNothing_whenGroupHasStudents() {

        Long groupId = group107.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(studentRepository.existsByGroupId(groupId)).thenReturn(true);

        assertThatThrownBy(() -> groupService.deleteById(groupId))
                .isInstanceOf(GroupHasStudentsException.class);

        verify(groupRepository, never()).delete(any());

    }

    @Test
    void deleteById_shouldThrowGroupHasLessonsException_whenGroupHasLessonsAndStudents() {

        Long groupId = group107.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group107));
        when(lessonRepository.existsByGroupId(groupId)).thenReturn(true);

        assertThatThrownBy(() -> groupService.deleteById(groupId))
                .isInstanceOf(GroupHasLessonsException.class);

        verify(studentRepository, never()).existsByGroupId(any());

    }

    @Test
    void deleteById_shouldThrowEntityNotFoundExceptionAndCheckNothing_whenGroupDoesNotExist() {

        Long groupId = group107.getId();

        when(groupRepository.findById(groupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.deleteById(groupId))
                .isInstanceOf(EntityNotFoundException.class);

        verify(groupRepository, never()).delete(any());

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

    /** The error of the database for a group whose name is already taken in the faculty. */
    private DataIntegrityViolationException nameConstraintViolation() {
        return violationOf(nameConstraint);
    }

    /** The error of the database for a violation that is not about the name of a group. */
    private DataIntegrityViolationException otherConstraintViolation() {
        return violationOf(otherConstraint);
    }

    private static DataIntegrityViolationException violationOf(String constraint) {
        return new DataIntegrityViolationException("Database error",
                new ConstraintViolationException("Database error", new SQLException(), constraint));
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
