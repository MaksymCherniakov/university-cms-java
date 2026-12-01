package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.LessonData;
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
import com.university_cms.repository.schedule.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonSampleDataTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @Mock
    private LessonRepository lessonRepository;

    @InjectMocks
    private LessonSampleData lessonSampleData;

    private final Faculty    faculty    = new Faculty("Faculty of IT", "FIT");
    private final Department department = new Department("Software Engineering", faculty);
    private final Subject    subject    = new Subject("Databases", "DB-101", department);
    private final Teacher    teacher    = new Teacher(
            new User("Ivan", "Petrenko", "ivan.petrenko@test.example", "hash", new HashSet<>()), department);
    private final Room       room       = new Room("Main", "301", 30);
    private final Group      group      = new Group("107", faculty);
    private final TimeSlot   timeSlot   = new TimeSlot(1, LocalTime.of(8, 30), LocalTime.of(10, 0), 15);

    private final LessonData mondayLesson = new LessonData(DayOfWeek.MONDAY, timeSlot.getPairNumber(),
            subject.getCode(), teacher.getUser().getLastName(), room.getName(), LessonType.LECTURE,
            List.of(faculty.getShortName() + "-" + group.getName()), true);

    private final List<LocalDate> mondays = List.of(
            LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 30),
            LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21),
            LocalDate.of(2026, 12, 28));

    @BeforeEach
    void mockPairs() {
        when(timeSlotRepository.findAllOrderedByPairNumber()).thenReturn(List.of(timeSlot));
    }

    @Test
    void create_shouldCreateTheLessonInEveryWeekFromTwoWeeksBeforeToFourWeeksAfter_whenOneLessonIsGiven() {

        List<Lesson> lessons = lessonSampleData.create(TODAY, List.of(mondayLesson), List.of(group), List.of(room),
                List.of(teacher), List.of(subject));

        assertThat(lessons)
                .extracting(Lesson::getDate)
                .containsExactlyElementsOf(mondays);

    }

    @Test
    void create_shouldCancelTheLessonOnlyInTheCurrentWeek_whenTheFileMarksItAsCancelled() {

        List<Lesson> lessons = lessonSampleData.create(TODAY, List.of(mondayLesson), List.of(group), List.of(room),
                List.of(teacher), List.of(subject));

        assertThat(lessons)
                .extracting(Lesson::isCancelled)
                .containsExactly(false, false, true, false, false, false, false);

    }

    @Test
    void create_shouldSaveAllCreatedLessons_whenLessonsAreCreated() {

        List<Lesson> lessons = lessonSampleData.create(TODAY, List.of(mondayLesson), List.of(group), List.of(room),
                List.of(teacher), List.of(subject));

        verify(lessonRepository).saveAll(lessons);

    }

}
