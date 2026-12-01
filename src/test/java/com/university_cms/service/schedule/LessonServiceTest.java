package com.university_cms.service.schedule;

import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.dto.view.schedule.LessonConflict;
import com.university_cms.dto.view.schedule.LessonConflictKind;
import com.university_cms.exception.schedule.LessonConflictException;
import com.university_cms.model.enums.LessonType;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.schedule.RoomRepository;
import com.university_cms.repository.schedule.TimeSlotRepository;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.repository.university.TeacherRepository;
import com.university_cms.service.mapper.schedule.LessonMapperImpl;
import com.university_cms.service.mapper.schedule.LessonMapper;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonServiceTest {

    private static final Long LESSON_ID = 1L;

    private static final String FACULTY_SHORT_NAME = "FIT";

    private static final Long SUBJECT_ID   = 10L;
    private static final Long TEACHER_ID   = 20L;
    private static final Long ROOM_ID      = 30L;
    private static final Long TIME_SLOT_ID = 40L;

    private static final Long OTHER_TEACHER_ID = 21L;
    private static final Long OTHER_ROOM_ID    = 31L;
    private static final Long OTHER_LESSON_ID  = 2L;

    private static final Long FIRST_GROUP_ID  = 1L;
    private static final Long SECOND_GROUP_ID = 2L;
    private static final Long NEXT_GROUP_ID   = 3L;

    private static final String FIRST_GROUP_NAME  = "107";
    private static final String SECOND_GROUP_NAME = "108";
    private static final String NEXT_GROUP_NAME   = "207";

    private static final LocalDate  LESSON_DATE = LocalDate.of(2026, 12, 1);
    private static final LessonType LESSON_TYPE = LessonType.LECTURE;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private TeacherRepository teacherRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @Mock
    private GroupRepository groupRepository;

    @Spy
    private LessonMapper lessonMapper = new LessonMapperImpl();

    @InjectMocks
    private LessonService lessonService;

    private final Faculty    faculty    = new Faculty("Faculty of IT", FACULTY_SHORT_NAME);
    private final Department department = new Department("Software Engineering", faculty);
    private final Subject    subject    = new Subject("Databases", "DB101", department);
    private final Teacher    teacher    = new Teacher(
            new User("Ivan", "Petrenko", "ivan.petrenko@test.example", "hash", new HashSet<>()), department);
    private final Room       room       = new Room("Main", "301", 30);
    private final TimeSlot   timeSlot   = new TimeSlot(1, LocalTime.of(8, 30), LocalTime.of(10, 0), 15);

    private final Teacher otherTeacher = new Teacher(
            new User("Olha", "Kovalenko", "olha.kovalenko@test.example", "hash", new HashSet<>()), department);
    private final Room    otherRoom    = new Room("Main", "302", 25);

    private final Group group107 = group(FIRST_GROUP_ID, FIRST_GROUP_NAME);
    private final Group group207 = group(NEXT_GROUP_ID, NEXT_GROUP_NAME);

    // Another lesson in the same pair. It shares only the teacher, only the room or only a group with the new lesson
    private final Lesson sameTeacherLesson = new Lesson(subject, teacher, otherRoom, timeSlot, LESSON_DATE,
            LessonType.PRACTICE, new HashSet<>(Set.of(group207)));
    private final Lesson sameRoomLesson    = new Lesson(subject, otherTeacher, room, timeSlot, LESSON_DATE,
            LessonType.PRACTICE, new HashSet<>(Set.of(group207)));
    private final Lesson sameGroupLesson   = new Lesson(subject, otherTeacher, otherRoom, timeSlot, LESSON_DATE,
            LessonType.PRACTICE, new HashSet<>(Set.of(group107, group207)));

    // The lesson that is edited
    private final Lesson editedLesson = new Lesson(subject, teacher, room, timeSlot, LESSON_DATE, LESSON_TYPE,
            new HashSet<>(Set.of(group107)));

    // How the busy teacher, room and group are named in the conflict
    private final String teacherName = teacher.getUser().getLastName() + " " + teacher.getUser().getFirstName();
    private final String roomName    = room.getBuilding() + ", " + room.getName();
    private final String groupName   = FACULTY_SHORT_NAME + "-" + group107.getName();

    @BeforeEach
    void setGeneratedIds() {

        ReflectionTestUtils.setField(teacher, "id", TEACHER_ID);
        ReflectionTestUtils.setField(otherTeacher, "id", OTHER_TEACHER_ID);
        ReflectionTestUtils.setField(room, "id", ROOM_ID);
        ReflectionTestUtils.setField(otherRoom, "id", OTHER_ROOM_ID);
        ReflectionTestUtils.setField(timeSlot, "id", TIME_SLOT_ID);

        ReflectionTestUtils.setField(sameTeacherLesson, "id", OTHER_LESSON_ID);
        ReflectionTestUtils.setField(sameRoomLesson, "id", OTHER_LESSON_ID);
        ReflectionTestUtils.setField(sameGroupLesson, "id", OTHER_LESSON_ID);
        ReflectionTestUtils.setField(editedLesson, "id", LESSON_ID);

    }

    @Test
    void findAllRows_shouldTakeAllColumnsAndSortedGroupNamesFromLinkedRecords_whenLessonIsForTwoGroups() {

        Group secondGroup = group(SECOND_GROUP_ID, SECOND_GROUP_NAME);
        Group firstGroup  = group(FIRST_GROUP_ID, FIRST_GROUP_NAME);

        Lesson lesson = lesson(Set.of(secondGroup, firstGroup));

        when(lessonRepository.findAll(any(Sort.class))).thenReturn(List.of(lesson));

        assertThat(lessonService.findAllRows()).containsExactly(new LessonRow(null, LESSON_DATE, 1,
                LocalTime.of(8, 30), LocalTime.of(10, 0), "Databases", LESSON_TYPE, "Ivan", "Petrenko",
                "Main", "301", false, List.of("FIT-107", "FIT-108")));

    }

    @Test
    void create_shouldSaveLessonWithAllLinks_whenAllReferencedRecordsExist() {

        Group firstGroup  = group(FIRST_GROUP_ID, FIRST_GROUP_NAME);
        Group secondGroup = group(SECOND_GROUP_ID, SECOND_GROUP_NAME);

        mockReferencedRecords();

        when(groupRepository.findAllById(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID)))
                .thenReturn(List.of(firstGroup, secondGroup));
        when(lessonRepository.save(any(Lesson.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Lesson lesson = lessonService.create(lessonForm(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID)));

        assertThat(lesson.getSubject()).isSameAs(subject);
        assertThat(lesson.getTeacher()).isSameAs(teacher);
        assertThat(lesson.getRoom()).isSameAs(room);
        assertThat(lesson.getTimeSlot()).isSameAs(timeSlot);
        assertThat(lesson.getDate()).isEqualTo(LESSON_DATE);
        assertThat(lesson.getType()).isEqualTo(LESSON_TYPE);
        assertThat(lesson.isCancelled()).isFalse();
        assertThat(lesson.getGroups())
                .extracting(Group::getName)
                .containsExactlyInAnyOrder(FIRST_GROUP_NAME, SECOND_GROUP_NAME);

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenOneOfTheGroupsDoesNotExist() {

        mockReferencedRecords();
        when(groupRepository.findAllById(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID)))
                .thenReturn(List.of(group(FIRST_GROUP_ID, FIRST_GROUP_NAME)));

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Groups [%d] not found".formatted(SECOND_GROUP_ID));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenTeacherDoesNotExist() {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(TEACHER_ID)).thenReturn(Optional.empty());

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form))
                .isInstanceOf(EntityNotFoundException.class);

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void cancel_shouldMarkLessonAsCancelled_whenLessonExists() {

        Lesson lesson = lesson(new HashSet<>());

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));

        Lesson cancelledLesson = lessonService.cancel(LESSON_ID);

        assertThat(cancelledLesson.isCancelled()).isTrue();

    }

    @Test
    void cancel_shouldThrowEntityNotFoundException_whenLessonDoesNotExist() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lessonService.cancel(LESSON_ID))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void update_shouldReplaceGroupsOfTheLesson_whenOtherGroupsAreGiven() {

        Lesson lesson = lesson(new HashSet<>(Set.of(group(FIRST_GROUP_ID, FIRST_GROUP_NAME))));

        Group nextGroup = group(NEXT_GROUP_ID, NEXT_GROUP_NAME);

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));
        mockReferencedRecords();
        when(groupRepository.findAllById(Set.of(NEXT_GROUP_ID))).thenReturn(List.of(nextGroup));

        Lesson updatedLesson = lessonService.update(LESSON_ID, lessonForm(Set.of(NEXT_GROUP_ID)));

        assertThat(updatedLesson.getGroups()).containsExactly(nextGroup);

    }

    @Test
    void create_shouldThrowLessonConflictExceptionAndSaveNothing_whenTeacherIsBusy() {

        mockReferencedRecords();
        mockBusyLessons(sameTeacherLesson);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form))
                .isInstanceOfSatisfying(LessonConflictException.class, exception ->
                        assertThat(exception.getConflicts())
                                .extracting(LessonConflict::kind, LessonConflict::busyName)
                                .containsExactly(tuple(LessonConflictKind.TEACHER, teacherName)));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void create_shouldThrowLessonConflictExceptionAndSaveNothing_whenRoomIsBusy() {

        mockReferencedRecords();
        mockBusyLessons(sameRoomLesson);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form))
                .isInstanceOfSatisfying(LessonConflictException.class, exception ->
                        assertThat(exception.getConflicts())
                                .extracting(LessonConflict::kind, LessonConflict::busyName)
                                .containsExactly(tuple(LessonConflictKind.ROOM, roomName)));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void create_shouldThrowLessonConflictExceptionAndSaveNothing_whenGroupIsBusy() {

        mockReferencedRecords();
        mockBusyLessons(sameGroupLesson);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form))
                .isInstanceOfSatisfying(LessonConflictException.class, exception ->
                        assertThat(exception.getConflicts())
                                .extracting(LessonConflict::kind, LessonConflict::busyName)
                                .containsExactly(tuple(LessonConflictKind.GROUP, groupName)));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void update_shouldNotCountLessonItselfAsConflict_whenOnlyTheLessonItselfIsFound() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));
        mockReferencedRecords();
        mockBusyLessons(editedLesson);

        Lesson updatedLesson = lessonService.update(LESSON_ID, lessonForm(Set.of(FIRST_GROUP_ID)));

        assertThat(updatedLesson).isSameAs(editedLesson);

    }

    @Test
    void update_shouldThrowLessonConflictExceptionAndChangeNothing_whenOtherLessonIsBusy() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));
        mockReferencedRecords();
        mockBusyLessons(sameTeacherLesson);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.update(LESSON_ID, form))
                .isInstanceOf(LessonConflictException.class);

        verify(lessonMapper, never()).update(any(), any(), any(), any(), any(), any(), any());

    }

    /** The new lesson is for group 107; the repository finds these lessons in the same date and pair. */
    private void mockBusyLessons(Lesson... busyLessons) {

        when(groupRepository.findAllById(Set.of(FIRST_GROUP_ID))).thenReturn(List.of(group107));
        when(lessonRepository.findAllConflicting(LESSON_DATE, TIME_SLOT_ID, TEACHER_ID, ROOM_ID,
                Set.of(FIRST_GROUP_ID))).thenReturn(List.of(busyLessons));

    }

    private void mockReferencedRecords() {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(TEACHER_ID)).thenReturn(Optional.of(teacher));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        when(timeSlotRepository.findById(TIME_SLOT_ID)).thenReturn(Optional.of(timeSlot));

    }

    private Lesson lesson(Set<Group> groups) {
        return new Lesson(subject, teacher, room, timeSlot, LESSON_DATE, LESSON_TYPE, groups);
    }

    private Group group(Long id, String name) {

        Group group = new Group(name, faculty);
        ReflectionTestUtils.setField(group, "id", id);

        return group;

    }

    private static LessonForm lessonForm(Set<Long> groupIds) {

        LessonForm form = new LessonForm();
        form.setSubjectId(SUBJECT_ID);
        form.setTeacherId(TEACHER_ID);
        form.setRoomId(ROOM_ID);
        form.setTimeSlotId(TIME_SLOT_ID);
        form.setDate(LESSON_DATE);
        form.setType(LESSON_TYPE);
        form.setGroupIds(groupIds);

        return form;

    }

}
