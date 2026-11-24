package com.university_cms.repository.university;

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
 * lessons. JUnit creates a new instance of the class for every test, so the fields below are new objects in every
 * test.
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

    private final Group group107 = new Group("107", faculty);
    private final Group group207 = new Group("207", faculty);
    private final Group group307 = new Group("307", faculty);

    private final Subject databases  = new Subject("Databases", "DB-101", department);
    private final Subject algorithms = new Subject("Algorithms", "ALG-101", department);
    private final Subject physics    = new Subject("Physics", "PHY-101", department);

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private EntityManager entityManager;

    /** The pairs are created by a migration, so the pair is read from the database; any of them is fine here. */
    private TimeSlot timeSlot;

    @BeforeEach
    void saveTestData() {

        persistAll(faculty, department, teacherUser, teacher, room, group107, group207, group307, databases,
                algorithms, physics);

        timeSlot = entityManager.createQuery("SELECT timeSlot FROM TimeSlot timeSlot", TimeSlot.class)
                .setMaxResults(1)
                .getSingleResult();

        saveLesson(databases, LESSON_DATE, Set.of(group107));
        saveLesson(databases, LESSON_DATE.plusDays(7), Set.of(group107));
        saveLesson(algorithms, LESSON_DATE.plusDays(1), Set.of(group107, group207));
        saveLesson(physics, LESSON_DATE.plusDays(2), Set.of(group207));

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

    private void saveLesson(Subject subject, LocalDate date, Set<Group> groups) {

        Lesson lesson = new Lesson(subject, teacher, room, timeSlot, date, LessonType.LECTURE, new HashSet<>(groups));
        entityManager.persist(lesson);

    }

    private void persistAll(Object... entities) {

        for (Object entity : entities) {
            entityManager.persist(entity);
        }

    }

}
