package com.university_cms.service.schedule;

import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.dto.view.schedule.ScheduleDay;
import com.university_cms.model.enums.LessonType;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.repository.university.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduleServiceTest {

    private static final SchedulePeriod DECEMBER = new SchedulePeriod(LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 31));

    private final Faculty    faculty    = new Faculty("Faculty of IT", "FIT");
    private final Department department = new Department("Software Engineering", faculty);
    private final Subject    subject    = new Subject("Databases", "DB-101", department);
    private final Room       room       = new Room("Main", "301", 30);
    private final TimeSlot   firstPair  = new TimeSlot(1, LocalTime.of(8, 30), LocalTime.of(10, 0), 15);
    private final TimeSlot   secondPair = new TimeSlot(2, LocalTime.of(10, 15), LocalTime.of(11, 45), 15);

    private final User    teacherAccount = new User("Ivan", "Petrenko", "ivan.petrenko@test.example", "hash",
            new HashSet<>());
    private final Teacher teacher        = new Teacher(teacherAccount, department);

    private final User    studentAccount      = new User("Olena", "Koval", "olena.koval@test.example", "hash",
            new HashSet<>());
    private final Student student             = new Student(studentAccount);
    private final Student studentWithoutGroup = new Student(studentAccount);

    private final Group group107 = new Group("107", faculty);
    private final Group group108 = new Group("108", faculty);

    private final Lesson mondayLecture  = new Lesson(subject, teacher, room, firstPair, LocalDate.of(2026, 12, 7),
            LessonType.LECTURE, new HashSet<>(Set.of(group108, group107)));
    private final Lesson mondayPractice = new Lesson(subject, teacher, room, secondPair, mondayLecture.getDate(),
            LessonType.PRACTICE, new HashSet<>(Set.of(group107)));
    private final Lesson fridayLab      = new Lesson(subject, teacher, room, firstPair, LocalDate.of(2026, 12, 11),
            LessonType.LAB, new HashSet<>(Set.of(group107)));

    private final LessonRow mondayLectureRow  = new LessonRow(null, mondayLecture.getDate(),
            firstPair.getPairNumber(), firstPair.getStartTime(), firstPair.getEndTime(), subject.getName(),
            mondayLecture.getType(), teacherAccount.getFirstName(), teacherAccount.getLastName(), room.getBuilding(),
            room.getName(), false, List.of(faculty.getShortName() + "-" + group107.getName(),
            faculty.getShortName() + "-" + group108.getName()));
    private final LessonRow mondayPracticeRow = new LessonRow(null, mondayPractice.getDate(),
            secondPair.getPairNumber(), secondPair.getStartTime(), secondPair.getEndTime(), subject.getName(),
            mondayPractice.getType(), teacherAccount.getFirstName(), teacherAccount.getLastName(),
            room.getBuilding(), room.getName(), false, List.of(faculty.getShortName() + "-" + group107.getName()));
    private final LessonRow fridayLabRow      = new LessonRow(null, fridayLab.getDate(),
            firstPair.getPairNumber(), firstPair.getStartTime(), firstPair.getEndTime(), subject.getName(),
            fridayLab.getType(), teacherAccount.getFirstName(), teacherAccount.getLastName(), room.getBuilding(),
            room.getName(), true, List.of(faculty.getShortName() + "-" + group107.getName()));

    private final List<ScheduleDay> mondayOnly      = List.of(
            new ScheduleDay(mondayLecture.getDate(), List.of(mondayLectureRow, mondayPracticeRow)));
    private final List<ScheduleDay> mondayAndFriday = List.of(
            new ScheduleDay(mondayLecture.getDate(), List.of(mondayLectureRow, mondayPracticeRow)),
            new ScheduleDay(fridayLab.getDate(), List.of(fridayLabRow)));

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private TeacherRepository teacherRepository;

    @InjectMocks
    private ScheduleService scheduleService;

    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(teacherAccount, "id", 21L);
        ReflectionTestUtils.setField(studentAccount, "id", 22L);
        ReflectionTestUtils.setField(teacher, "id", 7L);
        ReflectionTestUtils.setField(group107, "id", 3L);

        group107.addStudent(student);
        fridayLab.setCancelled(true);

    }

    @Test
    void findStudentSchedule_shouldReturnEmpty_whenAccountHasNoStudentProfile() {

        when(studentRepository.findWithGroupByUserId(studentAccount.getId())).thenReturn(Optional.empty());

        assertThat(scheduleService.findStudentSchedule(studentAccount.getId(), mondayLecture.getDate(),
                ScheduleView.DAY)).isEmpty();
        verifyNoInteractions(lessonRepository);

    }

    @Test
    void findStudentSchedule_shouldReturnEmpty_whenStudentHasNoGroup() {

        when(studentRepository.findWithGroupByUserId(studentAccount.getId()))
                .thenReturn(Optional.of(studentWithoutGroup));

        assertThat(scheduleService.findStudentSchedule(studentAccount.getId(), mondayLecture.getDate(),
                ScheduleView.DAY)).isEmpty();
        verifyNoInteractions(lessonRepository);

    }

    @Test
    void findStudentSchedule_shouldReturnLessonsOfOwnGroupForWholeMonthGroupedByDay_whenViewIsMonth() {

        when(studentRepository.findWithGroupByUserId(studentAccount.getId())).thenReturn(Optional.of(student));
        when(lessonRepository.findAllByGroupIdInPeriod(group107.getId(), DECEMBER.firstDay(), DECEMBER.lastDay()))
                .thenReturn(List.of(mondayLecture, mondayPractice, fridayLab));

        assertThat(scheduleService.findStudentSchedule(studentAccount.getId(), mondayPractice.getDate(),
                ScheduleView.MONTH)).contains(mondayAndFriday);

    }

    @Test
    void findStudentSchedule_shouldReturnNoDays_whenGroupHasNoLessonsInPeriod() {

        when(studentRepository.findWithGroupByUserId(studentAccount.getId())).thenReturn(Optional.of(student));
        when(lessonRepository.findAllByGroupIdInPeriod(group107.getId(), DECEMBER.firstDay(), DECEMBER.firstDay()))
                .thenReturn(List.of());

        assertThat(scheduleService.findStudentSchedule(studentAccount.getId(), DECEMBER.firstDay(),
                ScheduleView.DAY)).contains(List.of());

    }

    @Test
    void findTeacherSchedule_shouldReturnEmpty_whenAccountHasNoTeacherProfile() {

        when(teacherRepository.findByUserId(teacherAccount.getId())).thenReturn(Optional.empty());

        assertThat(scheduleService.findTeacherSchedule(teacherAccount.getId(), mondayLecture.getDate(),
                ScheduleView.DAY)).isEmpty();
        verifyNoInteractions(lessonRepository);

    }

    @Test
    void findTeacherSchedule_shouldReturnOwnLessonsOfThatDay_whenViewIsDay() {

        when(teacherRepository.findByUserId(teacherAccount.getId())).thenReturn(Optional.of(teacher));
        when(lessonRepository.findAllByTeacherIdInPeriod(teacher.getId(), mondayLecture.getDate(),
                mondayLecture.getDate())).thenReturn(List.of(mondayLecture, mondayPractice));

        assertThat(scheduleService.findTeacherSchedule(teacherAccount.getId(), mondayLecture.getDate(),
                ScheduleView.DAY)).contains(mondayOnly);

    }

    @Test
    void findTeacherSchedule_shouldReturnOwnLessonsForWholeMonthGroupedByDay_whenViewIsMonth() {

        when(teacherRepository.findByUserId(teacherAccount.getId())).thenReturn(Optional.of(teacher));
        when(lessonRepository.findAllByTeacherIdInPeriod(teacher.getId(), DECEMBER.firstDay(), DECEMBER.lastDay()))
                .thenReturn(List.of(mondayLecture, mondayPractice, fridayLab));

        assertThat(scheduleService.findTeacherSchedule(teacherAccount.getId(), fridayLab.getDate(),
                ScheduleView.MONTH)).contains(mondayAndFriday);

    }

}
