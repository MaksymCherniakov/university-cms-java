package com.university_cms.repository.university;

import com.university_cms.dto.row.university.PublicCourseRow;
import com.university_cms.dto.row.university.SubjectRow;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs on the PostgreSQL from application.yaml (no embedded database). Every test runs in a transaction that is
 * rolled back at the end, so the test data does not stay in the database.
 * <p>
 * The test data: the main group has two lessons of one subject (to check that a subject comes only once) and a
 * lecture together with the other group; the other group also has a subject of its own; the empty group has no
 * lessons. The main teacher teaches all these lessons and also has a cancelled lesson of a subject that has no other
 * lessons; the other teacher has a subject of their own; the idle teacher has no lessons. The lessons of the teachers
 * are for a separate group, so the subjects of the groups above do not change. JUnit creates a new instance of the
 * class for every test, so the fields below are new objects in every test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class SubjectRepositoryTest {

    private static final LocalDate LESSON_DATE = LocalDate.of(2030, 9, 2);

    private final Faculty    faculty     = new Faculty("Test faculty", "TST");
    private final Department department  = new Department("Test department", faculty);
    private final User       teacherUser = new User("Taras", "Teacher", "teacher@test.example", "hash", new HashSet<>());
    private final Teacher    teacher     = new Teacher(teacherUser, department);
    private final Room       room        = new Room("Test building", "T-1", 30);

    private final User    otherTeacherUser = new User("Olha", "Other", "other@test.example", "hash", new HashSet<>());
    private final Teacher otherTeacher     = new Teacher(otherTeacherUser, department);
    private final User    idleTeacherUser  = new User("Ihor", "Idle", "idle@test.example", "hash", new HashSet<>());
    private final Teacher idleTeacher      = new Teacher(idleTeacherUser, department);

    private final Group group107 = new Group("107", faculty);
    private final Group group207 = new Group("207", faculty);
    private final Group group307 = new Group("307", faculty);
    private final Group group407 = new Group("407", faculty);

    private final Subject databases  = new Subject("Databases", "DB-101", department);
    private final Subject algorithms = new Subject("Algorithms", "ALG-101", department);
    private final Subject physics    = new Subject("Physics", "PHY-101", department);
    private final Subject history    = new Subject("History", "HIS-101", department);
    private final Subject chemistry  = new Subject("Chemistry", "CHE-101", department);

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private EntityManager entityManager;

    /** The pairs are created by a migration, so the pair is read from the database; any of them is fine here. */
    private TimeSlot timeSlot;

    @BeforeEach
    void saveTestData() {

        persistAll(faculty, department, teacherUser, teacher, otherTeacherUser, otherTeacher, idleTeacherUser,
                idleTeacher, room, group107, group207, group307, group407, databases, algorithms, physics, history,
                chemistry);

        timeSlot = entityManager.createQuery("SELECT timeSlot FROM TimeSlot timeSlot", TimeSlot.class)
                .setMaxResults(1)
                .getSingleResult();

        saveLesson(teacher, databases, LESSON_DATE, Set.of(group107));
        saveLesson(teacher, databases, LESSON_DATE.plusDays(7), Set.of(group107));
        saveLesson(teacher, algorithms, LESSON_DATE.plusDays(1), Set.of(group107, group207));
        saveLesson(teacher, physics, LESSON_DATE.plusDays(2), Set.of(group207));
        saveLesson(teacher, history, LESSON_DATE.plusDays(3), Set.of(group407)).setCancelled(true);
        saveLesson(otherTeacher, chemistry, LESSON_DATE.plusDays(4), Set.of(group407));

    }

    @Test
    void findAllPublicCourses_shouldReturnCodeNameAndDepartmentNameSortedByName_whenSubjectsExist() {

        assertThat(subjectRepository.findAllPublicCourseRowBy(Sort.by("name")))
                .filteredOn(row -> row.departmentName().equals(department.getName()))
                .containsExactly(
                        new PublicCourseRow(algorithms.getCode(), algorithms.getName(), department.getName()),
                        new PublicCourseRow(chemistry.getCode(), chemistry.getName(), department.getName()),
                        new PublicCourseRow(databases.getCode(), databases.getName(), department.getName()),
                        new PublicCourseRow(history.getCode(), history.getName(), department.getName()),
                        new PublicCourseRow(physics.getCode(), physics.getName(), department.getName()));

    }

    @Test
    void findAllSubjectRowBy_shouldReturnIdCodeNameAndDepartmentSortedByName_whenSubjectsExist() {

        assertThat(subjectRepository.findAllSubjectRowBy(Sort.by("name")))
                .filteredOn(row -> row.departmentId().equals(department.getId()))
                .containsExactly(
                        new SubjectRow(algorithms.getId(), algorithms.getCode(), algorithms.getName(),
                                department.getId(), department.getName()),
                        new SubjectRow(chemistry.getId(), chemistry.getCode(), chemistry.getName(),
                                department.getId(), department.getName()),
                        new SubjectRow(databases.getId(), databases.getCode(), databases.getName(),
                                department.getId(), department.getName()),
                        new SubjectRow(history.getId(), history.getCode(), history.getName(),
                                department.getId(), department.getName()),
                        new SubjectRow(physics.getId(), physics.getCode(), physics.getName(),
                                department.getId(), department.getName()));

    }

    @Test
    void findAllByGroupId_shouldReturnEverySubjectOnceSortedByName_whenGroupHasSeveralLessonsOfOneSubject() {

        assertThat(subjectRepository.findAllByGroupId(group107.getId()))
                .containsExactly(algorithms, databases);

    }

    @Test
    void findAllByGroupId_shouldReturnOnlySubjectsOfThatGroup_whenAnotherGroupHasOtherSubjects() {

        assertThat(subjectRepository.findAllByGroupId(group207.getId()))
                .containsExactly(algorithms, physics);

    }

    @Test
    void findAllByGroupId_shouldReturnEmptyList_whenGroupHasNoLessons() {

        assertThat(subjectRepository.findAllByGroupId(group307.getId())).isEmpty();

    }

    @Test
    void findAllByGroupId_shouldLoadDepartmentTogetherWithSubject_whenGroupHasLessons() {

        entityManager.flush();
        entityManager.clear();

        Subject foundSubject = subjectRepository.findAllByGroupId(group107.getId()).getFirst();
        boolean departmentIsLoaded = entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundSubject, "department");

        assertThat(departmentIsLoaded).isTrue();

    }

    @Test
    void findAllByTeacherId_shouldReturnEverySubjectOnceSortedByNameWithCancelledLessons_whenTeacherHasLessons() {

        assertThat(subjectRepository.findAllByTeacherId(teacher.getId()))
                .containsExactly(algorithms, databases, history, physics);

    }

    @Test
    void findAllByTeacherId_shouldReturnOnlySubjectsOfThatTeacher_whenAnotherTeacherHasOtherSubjects() {

        assertThat(subjectRepository.findAllByTeacherId(otherTeacher.getId()))
                .containsExactly(chemistry);

    }

    @Test
    void findAllByTeacherId_shouldReturnEmptyList_whenTeacherHasNoLessons() {
        assertThat(subjectRepository.findAllByTeacherId(idleTeacher.getId())).isEmpty();
    }

    @Test
    void findAllByTeacherId_shouldLoadDepartmentTogetherWithSubject_whenTeacherHasLessons() {

        entityManager.flush();
        entityManager.clear();

        Subject foundSubject = subjectRepository.findAllByTeacherId(teacher.getId()).getFirst();
        boolean departmentIsLoaded = entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundSubject, "department");

        assertThat(departmentIsLoaded).isTrue();

    }

    private Lesson saveLesson(Teacher lessonTeacher, Subject subject, LocalDate date, Set<Group> groups) {

        Lesson lesson = new Lesson(subject, lessonTeacher, room, timeSlot, date, LessonType.LECTURE,
                new HashSet<>(groups));
        entityManager.persist(lesson);

        return lesson;

    }

    private void persistAll(Object... entities) {

        for (Object entity : entities) {
            entityManager.persist(entity);
        }

    }

}
