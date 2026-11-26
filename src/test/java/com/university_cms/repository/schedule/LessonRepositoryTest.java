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
 * The test data: one lesson for two groups together, and a third group without lessons. JUnit creates a new instance
 * of the class for every test, so the fields below are new objects in every test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class LessonRepositoryTest {

    private final Faculty    faculty     = new Faculty("Test faculty", "TST");
    private final Department department  = new Department("Test department", faculty);
    private final User       teacherUser = new User("Taras", "Teacher", "teacher@test.example", "hash", new HashSet<>());
    private final Teacher    teacher     = new Teacher(teacherUser, department);
    private final Room       room        = new Room("Test building", "T-1", 30);
    private final Subject    subject     = new Subject("Databases", "DB-101", department);

    private final Group group107 = new Group("107", faculty);
    private final Group group207 = new Group("207", faculty);
    private final Group group307 = new Group("307", faculty);

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void saveTestData() {

        persistAll(faculty, department, teacherUser, teacher, room, subject, group107, group207, group307);

        // The pairs are created by a migration, so the pair is read from the database; any of them is fine here.
        TimeSlot timeSlot = entityManager.createQuery("SELECT timeSlot FROM TimeSlot timeSlot", TimeSlot.class)
                .setMaxResults(1)
                .getSingleResult();

        Lesson lesson = new Lesson(subject, teacher, room, timeSlot, LocalDate.of(2030, 9, 2), LessonType.LECTURE,
                new HashSet<>(Set.of(group107, group207)));
        entityManager.persist(lesson);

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

    private void persistAll(Object... entities) {

        for (Object entity : entities) {
            entityManager.persist(entity);
        }

    }

}
