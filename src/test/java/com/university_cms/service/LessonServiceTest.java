package com.university_cms.service;

import com.university_cms.dto.form.LessonForm;
import com.university_cms.dto.row.LessonGroupRow;
import com.university_cms.dto.row.LessonRow;
import com.university_cms.model.Group;
import com.university_cms.model.Lesson;
import com.university_cms.model.Room;
import com.university_cms.model.Subject;
import com.university_cms.model.Teacher;
import com.university_cms.model.TimeSlot;
import com.university_cms.model.enums.LessonType;
import com.university_cms.repository.GroupRepository;
import com.university_cms.repository.LessonRepository;
import com.university_cms.repository.RoomRepository;
import com.university_cms.repository.SubjectRepository;
import com.university_cms.repository.TeacherRepository;
import com.university_cms.repository.TimeSlotRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonServiceTest {

    private static final Long LESSON_ID        = 1L;
    private static final Long SECOND_LESSON_ID = 2L;

    private static final String FACULTY_SHORT_NAME = "FIT";

    private static final Long SUBJECT_ID   = 10L;
    private static final Long TEACHER_ID   = 20L;
    private static final Long ROOM_ID      = 30L;
    private static final Long TIME_SLOT_ID = 40L;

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

    @InjectMocks
    private LessonService lessonService;

    private final Subject  subject  = new Subject();
    private final Teacher  teacher  = new Teacher();
    private final Room     room     = new Room();
    private final TimeSlot timeSlot = new TimeSlot();

    @Test
    void findAllRows_shouldAddGroupsToTheirLessons_whenLessonsHaveGroups() {

        LessonRow lectureForTwoGroups = lessonRow(LESSON_ID);
        LessonRow practiceForOneGroup = lessonRow(SECOND_LESSON_ID);

        when(lessonRepository.findAllRows()).thenReturn(List.of(lectureForTwoGroups, practiceForOneGroup));
        when(lessonRepository.findGroupRowsByLessonIds(List.of(LESSON_ID, SECOND_LESSON_ID))).thenReturn(List.of(
                new LessonGroupRow(LESSON_ID, FACULTY_SHORT_NAME, FIRST_GROUP_NAME),
                new LessonGroupRow(LESSON_ID, FACULTY_SHORT_NAME, SECOND_GROUP_NAME),
                new LessonGroupRow(SECOND_LESSON_ID, FACULTY_SHORT_NAME, NEXT_GROUP_NAME)));

        List<LessonRow> rows = lessonService.findAllRows();

        assertThat(rows).extracting(LessonRow::groupNames).containsExactly(
                List.of("FIT-107", "FIT-108"),
                List.of("FIT-207"));

    }

    @Test
    void findAllRows_shouldNotQueryGroups_whenThereAreNoLessons() {

        when(lessonRepository.findAllRows()).thenReturn(List.of());

        assertThat(lessonService.findAllRows()).isEmpty();

        verify(lessonRepository, never()).findGroupRowsByLessonIds(any());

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

        assertThatThrownBy(() -> lessonService.create(lessonForm(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID))))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Groups [%d] not found".formatted(SECOND_GROUP_ID));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenTeacherDoesNotExist() {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(TEACHER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lessonService.create(lessonForm(Set.of(FIRST_GROUP_ID))))
                .isInstanceOf(EntityNotFoundException.class);

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void cancel_shouldMarkLessonAsCancelled_whenLessonExists() {

        Lesson lesson = new Lesson();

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

        Lesson lesson = new Lesson();
        lesson.getGroups().add(group(FIRST_GROUP_ID, FIRST_GROUP_NAME));

        Group nextGroup = group(NEXT_GROUP_ID, NEXT_GROUP_NAME);

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));
        mockReferencedRecords();
        when(groupRepository.findAllById(Set.of(NEXT_GROUP_ID))).thenReturn(List.of(nextGroup));

        Lesson updatedLesson = lessonService.update(LESSON_ID, lessonForm(Set.of(NEXT_GROUP_ID)));

        assertThat(updatedLesson.getGroups()).containsExactly(nextGroup);

    }

    private void mockReferencedRecords() {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(TEACHER_ID)).thenReturn(Optional.of(teacher));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        when(timeSlotRepository.findById(TIME_SLOT_ID)).thenReturn(Optional.of(timeSlot));

    }

    /** Group has no setId (the id is generated by the database), so the test sets the field directly. */
    private static Group group(Long id, String name) {

        Group group = new Group();
        group.setName(name);
        ReflectionTestUtils.setField(group, "id", id);

        return group;

    }

    private static LessonRow lessonRow(Long lessonId) {

        return new LessonRow(lessonId, LESSON_DATE, 1, LocalTime.of(8, 30), LocalTime.of(10, 0), "Databases",
                LESSON_TYPE, "Ivan", "Petrenko", "Main", "301", false);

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
