package com.university_cms.repository.schedule;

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
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs on the PostgreSQL from application.yaml (no embedded database). Every test runs in a transaction that is
 * rolled back at the end, so the test data does not stay in the database.
 * <p>
 * The test data: the lessons of one teacher and group 107 in December 2030 (on the first and the last day, two pairs
 * on the first day, one cancelled), lessons on the day before and the day after December, a lecture for groups 107 and
 * 207 together, a lesson of another teacher for group 108, and group 307 without lessons. JUnit creates a new instance
 * of the class for every test, so the fields below are new objects in every test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class LessonRepositoryTest {

    private final Faculty    faculty          = new Faculty("Test faculty", "TST");
    private final Department department       = new Department("Test department", faculty);
    private final User       teacherUser      = new User("Taras", "Teacher", "teacher@test.example", "hash",
            new HashSet<>());
    private final Teacher    teacher          = new Teacher(teacherUser, department);
    private final User       otherTeacherUser = new User("Olha", "Other", "other.teacher@test.example", "hash",
            new HashSet<>());
    private final Teacher    otherTeacher     = new Teacher(otherTeacherUser, department);
    private final Room       room             = new Room("Test building", "T-1", 30);
    private final Room       otherRoom        = new Room("Test building", "T-2", 20);
    private final Subject    subject          = new Subject("Databases", "DB-101", department);

    private final Group group107 = new Group("107", faculty);
    private final Group group108 = new Group("108", faculty);
    private final Group group207 = new Group("207", faculty);
    private final Group group307 = new Group("307", faculty);

    private final Lesson dayBeforeLesson    = new Lesson(subject, teacher, room, null, LocalDate.of(2030, 11, 30),
            LessonType.PRACTICE, new HashSet<>(Set.of(group107)));
    private final Lesson firstDaySecondPair = new Lesson(subject, teacher, room, null, LocalDate.of(2030, 12, 1),
            LessonType.PRACTICE, new HashSet<>(Set.of(group107)));
    private final Lesson firstDayLecture    = new Lesson(subject, teacher, room, null, LocalDate.of(2030, 12, 1),
            LessonType.LECTURE, new HashSet<>(Set.of(group107, group207)));
    private final Lesson cancelledLesson    = new Lesson(subject, teacher, room, null, LocalDate.of(2030, 12, 10),
            LessonType.LAB, new HashSet<>(Set.of(group107)));
    private final Lesson otherTeacherLesson = new Lesson(subject, otherTeacher, room, null,
            LocalDate.of(2030, 12, 15), LessonType.PRACTICE, new HashSet<>(Set.of(group108)));
    private final Lesson lastDayLesson      = new Lesson(subject, teacher, room, null, LocalDate.of(2030, 12, 31),
            LessonType.PRACTICE, new HashSet<>(Set.of(group107)));
    private final Lesson dayAfterLesson     = new Lesson(subject, teacher, room, null, LocalDate.of(2031, 1, 1),
            LessonType.PRACTICE, new HashSet<>(Set.of(group107)));

    private TimeSlot firstPair;
    private TimeSlot secondPair;
    private TimeSlot thirdPair;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void saveTestData() {

        List<TimeSlot> pairs = timeSlotRepository.findAllOrderedByPairNumber();

        firstPair  = pairs.get(0);
        secondPair = pairs.get(1);
        thirdPair  = pairs.get(2);

        dayBeforeLesson.setTimeSlot(firstPair);
        firstDaySecondPair.setTimeSlot(secondPair);
        firstDayLecture.setTimeSlot(firstPair);
        cancelledLesson.setTimeSlot(firstPair);
        cancelledLesson.setCancelled(true);
        otherTeacherLesson.setTimeSlot(firstPair);
        lastDayLesson.setTimeSlot(firstPair);
        dayAfterLesson.setTimeSlot(firstPair);

        persistAll(faculty, department, teacherUser, teacher, otherTeacherUser, otherTeacher, room, otherRoom,
                subject, group107, group108, group207, group307, dayBeforeLesson, firstDaySecondPair, firstDayLecture,
                cancelledLesson, otherTeacherLesson, lastDayLesson, dayAfterLesson);

        entityManager.flush();
        entityManager.clear();

    }

    @Test
    void existsByGroupId_shouldReturnTrue_whenGroupHasLesson() {
        assertThat(lessonRepository.existsByGroupId(group107.getId())).isTrue();
    }

    @Test
    void existsByGroupId_shouldReturnTrue_whenLessonIsSharedWithAnotherGroup() {
        assertThat(lessonRepository.existsByGroupId(group207.getId())).isTrue();
    }

    @Test
    void existsByGroupId_shouldReturnFalse_whenGroupHasNoLessons() {
        assertThat(lessonRepository.existsByGroupId(group307.getId())).isFalse();
    }

    @Test
    void findAllInPeriod_shouldReturnAllLessonsFromFirstToLastDaySortedByDateAndPair_whenPeriodIsMonth() {

        List<Lesson> lessons = lessonRepository.findAllInPeriod(firstDayLecture.getDate(), lastDayLesson.getDate());

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId(), firstDaySecondPair.getId(), cancelledLesson.getId(),
                        otherTeacherLesson.getId(), lastDayLesson.getId());

    }

    @Test
    void findAllInPeriod_shouldReturnOnlyLessonsOfThatDay_whenFirstAndLastDayAreTheSame() {

        List<Lesson> lessons = lessonRepository.findAllInPeriod(firstDayLecture.getDate(), firstDayLecture.getDate());

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId(), firstDaySecondPair.getId());

    }

    @Test
    void findAllInPeriod_shouldLoadLinkedRecordsWithTheSameQuery_whenLessonsAreFound() {
        assertLinkedRecordsLoaded(lessonRepository.findAllInPeriod(firstDayLecture.getDate(),
                lastDayLesson.getDate()));
    }

    @Test
    void findAllByGroupIdInPeriod_shouldReturnLessonsOfGroupInPeriodSortedByDateAndPair_whenGroupHasLessons() {

        List<Lesson> lessons = lessonRepository.findAllByGroupIdInPeriod(group107.getId(), firstDayLecture.getDate(),
                lastDayLesson.getDate());

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId(), firstDaySecondPair.getId(), cancelledLesson.getId(),
                        lastDayLesson.getId());

    }

    @Test
    void findAllByGroupIdInPeriod_shouldReturnLessonWithAllItsGroups_whenLessonIsSharedWithAnotherGroup() {

        List<Lesson> lessons = lessonRepository.findAllByGroupIdInPeriod(group207.getId(), firstDayLecture.getDate(),
                lastDayLesson.getDate());

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId());
        assertThat(lessons.getFirst().getGroups())
                .extracting(Group::getName)
                .containsExactlyInAnyOrder(group107.getName(), group207.getName());

    }

    @Test
    void findAllByGroupIdInPeriod_shouldReturnEmptyList_whenGroupHasNoLessonsInPeriod() {
        assertThat(lessonRepository.findAllByGroupIdInPeriod(group307.getId(), firstDayLecture.getDate(),
                lastDayLesson.getDate())).isEmpty();
    }

    @Test
    void findAllByGroupIdInPeriod_shouldLoadLinkedRecordsWithTheSameQuery_whenLessonsAreFound() {
        assertLinkedRecordsLoaded(lessonRepository.findAllByGroupIdInPeriod(group107.getId(),
                firstDayLecture.getDate(), lastDayLesson.getDate()));
    }

    @Test
    void findAllByTeacherIdInPeriod_shouldReturnLessonsOfTeacherInPeriodSortedByDateAndPair_whenTeacherHasLessons() {

        List<Lesson> lessons = lessonRepository.findAllByTeacherIdInPeriod(teacher.getId(),
                firstDayLecture.getDate(), lastDayLesson.getDate());

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId(), firstDaySecondPair.getId(), cancelledLesson.getId(),
                        lastDayLesson.getId());

    }

    @Test
    void findAllByTeacherIdInPeriod_shouldReturnOnlyOwnLessons_whenAnotherTeacherHasLessonsInPeriod() {

        List<Lesson> lessons = lessonRepository.findAllByTeacherIdInPeriod(otherTeacher.getId(),
                firstDayLecture.getDate(), lastDayLesson.getDate());

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(otherTeacherLesson.getId());

    }

    @Test
    void findAllByTeacherIdInPeriod_shouldReturnEmptyList_whenTeacherHasNoLessonsInPeriod() {
        assertThat(lessonRepository.findAllByTeacherIdInPeriod(otherTeacher.getId(), firstDayLecture.getDate(),
                firstDayLecture.getDate())).isEmpty();
    }

    @Test
    void findAllByTeacherIdInPeriod_shouldLoadLinkedRecordsWithTheSameQuery_whenLessonsAreFound() {
        assertLinkedRecordsLoaded(lessonRepository.findAllByTeacherIdInPeriod(teacher.getId(),
                firstDayLecture.getDate(), lastDayLesson.getDate()));
    }

    @Test
    void findAllConflicting_shouldReturnLesson_whenOnlyTeacherIsBusyAtThatDateAndPair() {

        List<Lesson> lessons = lessonRepository.findAllConflicting(firstDayLecture.getDate(), firstPair.getId(),
                teacher.getId(), otherRoom.getId(), Set.of(group307.getId()));

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId());

    }

    @Test
    void findAllConflicting_shouldReturnLesson_whenOnlyRoomIsBusyAtThatDateAndPair() {

        List<Lesson> lessons = lessonRepository.findAllConflicting(firstDayLecture.getDate(), firstPair.getId(),
                otherTeacher.getId(), room.getId(), Set.of(group307.getId()));

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId());

    }

    @Test
    void findAllConflicting_shouldReturnLessonWithAllItsGroups_whenOnlyOneOfItsGroupsIsBusy() {

        List<Lesson> lessons = lessonRepository.findAllConflicting(firstDayLecture.getDate(), firstPair.getId(),
                otherTeacher.getId(), otherRoom.getId(), Set.of(group207.getId(), group307.getId()));

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId());
        assertThat(lessons.getFirst().getGroups())
                .extracting(Group::getName)
                .containsExactlyInAnyOrder(group107.getName(), group207.getName());

    }

    @Test
    void findAllConflicting_shouldReturnLessonOnce_whenTeacherRoomAndGroupsAreAllBusy() {

        List<Lesson> lessons = lessonRepository.findAllConflicting(firstDayLecture.getDate(), firstPair.getId(),
                teacher.getId(), room.getId(), Set.of(group107.getId(), group207.getId()));

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDayLecture.getId());

    }

    @Test
    void findAllConflicting_shouldReturnNothing_whenTeacherRoomAndGroupsAreFree() {

        assertThat(lessonRepository.findAllConflicting(firstDayLecture.getDate(), firstPair.getId(),
                otherTeacher.getId(), otherRoom.getId(), Set.of(group307.getId()))).isEmpty();

    }

    @Test
    void findAllConflicting_shouldReturnNothing_whenPairIsAnotherOne() {

        assertThat(lessonRepository.findAllConflicting(firstDayLecture.getDate(), thirdPair.getId(),
                teacher.getId(), room.getId(), Set.of(group107.getId()))).isEmpty();

    }

    @Test
    void findAllConflicting_shouldReturnNothing_whenDateIsAnotherOne() {

        assertThat(lessonRepository.findAllConflicting(firstDayLecture.getDate().plusDays(1), firstPair.getId(),
                teacher.getId(), room.getId(), Set.of(group107.getId()))).isEmpty();

    }

    @Test
    void findAllConflicting_shouldNotCountCancelledLesson_whenItUsesTheSameTeacherRoomAndGroup() {

        assertThat(lessonRepository.findAllConflicting(cancelledLesson.getDate(), firstPair.getId(),
                teacher.getId(), room.getId(), Set.of(group107.getId()))).isEmpty();

    }

    @Test
    void findAllConflicting_shouldReturnOnlyLessonOfThatPair_whenTeacherHasLessonsInTwoPairsOfTheDay() {

        List<Lesson> lessons = lessonRepository.findAllConflicting(firstDayLecture.getDate(), secondPair.getId(),
                teacher.getId(), room.getId(), Set.of(group107.getId()));

        assertThat(lessons)
                .extracting(Lesson::getId)
                .containsExactly(firstDaySecondPair.getId());

    }

    @Test
    void findAllConflicting_shouldLoadLinkedRecordsWithTheSameQuery_whenLessonsAreFound() {
        assertLinkedRecordsLoaded(lessonRepository.findAllConflicting(firstDayLecture.getDate(), firstPair.getId(),
                teacher.getId(), room.getId(), Set.of(group107.getId())));
    }

    @Test
    void existsFutureByTeacherUserId_shouldReturnTrue_whenTeacherHasLessonOnTheGivenDay() {

        boolean exists = lessonRepository.existsFutureByTeacherUserId(teacherUser.getId(), dayAfterLesson.getDate());

        assertThat(exists).isTrue();

    }

    @Test
    void existsFutureByTeacherUserId_shouldReturnFalse_whenAllLessonsOfTeacherArePast() {

        boolean exists = lessonRepository.existsFutureByTeacherUserId(teacherUser.getId(),
                dayAfterLesson.getDate().plusDays(1));

        assertThat(exists).isFalse();

    }

    @Test
    void existsFutureByTeacherUserId_shouldReturnFalse_whenOnlyAnotherTeacherHasFutureLessons() {

        boolean exists = lessonRepository.existsFutureByTeacherUserId(otherTeacherUser.getId(),
                otherTeacherLesson.getDate().plusDays(1));

        assertThat(exists).isFalse();

    }

    private static void assertLinkedRecordsLoaded(List<Lesson> lessons) {

        assertThat(lessons).isNotEmpty();

        for (Lesson lesson : lessons) {
            assertThat(Hibernate.isInitialized(lesson.getSubject())).isTrue();
            assertThat(Hibernate.isInitialized(lesson.getTeacher())).isTrue();
            assertThat(Hibernate.isInitialized(lesson.getTeacher().getUser())).isTrue();
            assertThat(Hibernate.isInitialized(lesson.getRoom())).isTrue();
            assertThat(Hibernate.isInitialized(lesson.getTimeSlot())).isTrue();
            assertThat(Hibernate.isInitialized(lesson.getGroups())).isTrue();
            for (Group group : lesson.getGroups()) {
                assertThat(Hibernate.isInitialized(group.getFaculty())).isTrue();
            }
        }

    }

    private void persistAll(Object... entities) {
        for (Object entity : entities) {
            entityManager.persist(entity);
        }
    }

}
