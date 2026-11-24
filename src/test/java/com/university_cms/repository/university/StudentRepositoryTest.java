package com.university_cms.repository.university;

import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs on the PostgreSQL from application.yaml (no embedded database). Every test runs in a transaction that is
 * rolled back at the end, so the test data does not stay in the database.
 * <p>
 * The test data: the main group has three students (two of them with the same last name, to check the sorting by
 * first name), the other group has one student, the empty group has none, and one more student has no group.
 * JUnit creates a new instance of the class for every test, so the fields below are new objects in every test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class StudentRepositoryTest {

    private final Faculty faculty = new Faculty("Test faculty", "TST");

    private final Group group107 = new Group("107", faculty);
    private final Group group207 = new Group("207", faculty);
    private final Group group307 = new Group("307", faculty);

    private final Student shevchenkoOlena = student("Olena", "Shevchenko");
    private final Student bondarAndrii    = student("Andrii", "Bondar");
    private final Student bondarIryna     = student("Iryna", "Bondar");
    private final Student kovalenkoPetro  = student("Petro", "Kovalenko");
    private final Student melnykMaria     = student("Maria", "Melnyk");

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void saveTestData() {

        persistAll(faculty, group107, group207, group307);

        for (Student student : new Student[]{shevchenkoOlena, bondarAndrii, bondarIryna, kovalenkoPetro, melnykMaria}) {
            persistAll(student.getUser(), student);
        }

        group107.addStudent(shevchenkoOlena);
        group107.addStudent(bondarAndrii);
        group107.addStudent(bondarIryna);
        group207.addStudent(kovalenkoPetro);

    }

    @Test
    void findAllByGroupIdWithUser_shouldReturnOnlyStudentsOfGroupSortedByName_whenSeveralGroupsHaveStudents() {

        assertThat(studentRepository.findAllByGroupIdWithUser(group107.getId()))
                .containsExactly(bondarAndrii, bondarIryna, shevchenkoOlena);

    }

    @Test
    void findAllByGroupIdWithUser_shouldReturnStudentOfOtherGroup_whenOtherGroupIsGiven() {

        assertThat(studentRepository.findAllByGroupIdWithUser(group207.getId()))
                .containsExactly(kovalenkoPetro);

    }

    @Test
    void findAllByGroupIdWithUser_shouldReturnEmptyList_whenGroupHasNoStudents() {

        assertThat(studentRepository.findAllByGroupIdWithUser(group307.getId())).isEmpty();

    }

    @Test
    void findAllByGroupIdWithUser_shouldNotReturnStudent_whenStudentHasNoGroup() {

        assertThat(studentRepository.findAllByGroupIdWithUser(group107.getId()))
                .doesNotContain(melnykMaria);

    }

    @Test
    void findAllByGroupIdWithUser_shouldLoadUserTogetherWithStudent_whenGroupHasStudents() {

        entityManager.flush();
        entityManager.clear();

        Student foundStudent = studentRepository.findAllByGroupIdWithUser(group107.getId()).getFirst();
        boolean userIsLoaded = entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundStudent, "user");

        assertThat(userIsLoaded).isTrue();

    }

    /** A student without a group. The email is built from the name, so every student has a different one. */
    private static Student student(String firstName, String lastName) {

        String email = (firstName + "." + lastName + "@test.example").toLowerCase();

        return new Student(new User(firstName, lastName, email, "hash", new HashSet<>()));

    }

    private void persistAll(Object... entities) {

        for (Object entity : entities) {
            entityManager.persist(entity);
        }

    }

}
