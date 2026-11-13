package com.university_cms.service;

import com.university_cms.dto.LessonForm;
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

import java.time.LocalDate;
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

    private static final LocalDate LESSON_DATE = LocalDate.of(2026, 12, 1);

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

    private final Subject subject = new Subject();
    private final Teacher teacher = new Teacher();
    private final Room room = new Room();
    private final TimeSlot timeSlot = new TimeSlot();

    @Test
    void create_savesLessonWithAllLinks_whenAllReferencedRecordsExist() {
        Group firstGroup = new Group();
        firstGroup.setName("107");
        Group secondGroup = new Group();
        secondGroup.setName("108");
        mockReferencedRecords();
        when(groupRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(firstGroup, secondGroup));
        when(lessonRepository.save(any(Lesson.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Lesson lesson = lessonService.create(lessonForm(Set.of(1L, 2L)));

        assertThat(lesson.getSubject()).isSameAs(subject);
        assertThat(lesson.getTeacher()).isSameAs(teacher);
        assertThat(lesson.getRoom()).isSameAs(room);
        assertThat(lesson.getTimeSlot()).isSameAs(timeSlot);
        assertThat(lesson.getDate()).isEqualTo(LESSON_DATE);
        assertThat(lesson.getType()).isEqualTo(LessonType.LECTURE);
        assertThat(lesson.isCancelled()).isFalse();
        assertThat(lesson.getGroups()).extracting(Group::getName).containsExactlyInAnyOrder("107", "108");
    }

    @Test
    void create_throwsEntityNotFoundException_andSavesNothing_whenOneOfTheGroupsDoesNotExist() {
        mockReferencedRecords();
        when(groupRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(new Group()));

        assertThatThrownBy(() -> lessonService.create(lessonForm(Set.of(1L, 2L))))
                .isInstanceOf(EntityNotFoundException.class);
        verify(lessonRepository, never()).save(any());
    }

    @Test
    void create_throwsEntityNotFoundException_andSavesNothing_whenTeacherDoesNotExist() {
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lessonService.create(lessonForm(Set.of(1L))))
                .isInstanceOf(EntityNotFoundException.class);
        verify(lessonRepository, never()).save(any());
    }

    @Test
    void cancel_marksLessonAsCancelled_whenLessonExists() {
        Lesson lesson = new Lesson();
        when(lessonRepository.findById(1L)).thenReturn(Optional.of(lesson));

        Lesson cancelledLesson = lessonService.cancel(1L);

        assertThat(cancelledLesson.isCancelled()).isTrue();
    }

    @Test
    void cancel_throwsEntityNotFoundException_whenLessonDoesNotExist() {
        when(lessonRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lessonService.cancel(1L))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void update_replacesGroupsOfTheLesson() {
        Lesson lesson = new Lesson();
        lesson.getGroups().add(new Group());
        Group currentGroup = new Group();
        currentGroup.setName("207");
        when(lessonRepository.findById(1L)).thenReturn(Optional.of(lesson));
        mockReferencedRecords();
        when(groupRepository.findAllById(Set.of(3L))).thenReturn(List.of(currentGroup));

        Lesson updatedLesson = lessonService.update(1L, lessonForm(Set.of(3L)));

        assertThat(updatedLesson.getGroups()).containsExactly(currentGroup);
    }

    private void mockReferencedRecords() {
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(20L)).thenReturn(Optional.of(teacher));
        when(roomRepository.findById(30L)).thenReturn(Optional.of(room));
        when(timeSlotRepository.findById(40L)).thenReturn(Optional.of(timeSlot));
    }

    private static LessonForm lessonForm(Set<Long> groupIds) {
        LessonForm form = new LessonForm();
        form.setSubjectId(10L);
        form.setTeacherId(20L);
        form.setRoomId(30L);
        form.setTimeSlotId(40L);
        form.setDate(LESSON_DATE);
        form.setType(LessonType.LECTURE);
        form.setGroupIds(groupIds);
        return form;
    }
}
