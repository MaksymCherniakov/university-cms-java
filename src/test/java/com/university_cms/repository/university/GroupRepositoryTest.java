package com.university_cms.repository.university;

import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs on the PostgreSQL from application.yaml (no embedded database). Every test runs in a transaction that is
 * rolled back at the end, so the test data does not stay in the database.
 * <p>
 * The test data: the same group name in two faculties, because the name is unique only inside a faculty.
 * JUnit creates a new instance of the class for every test, so the fields below are new objects in every test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class GroupRepositoryTest {

    private final Faculty faculty      = new Faculty("Test faculty", "TST");
    private final Faculty otherFaculty = new Faculty("Other faculty", "OTH");

    private final Group group107 = new Group("107", faculty);

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void saveTestData() {

        entityManager.persist(faculty);
        entityManager.persist(otherFaculty);
        entityManager.persist(group107);

    }

    @Test
    void existsByFacultyIdAndName_shouldReturnTrue_whenFacultyHasGroupWithThisName() {
        assertThat(groupRepository.existsByFacultyIdAndName(faculty.getId(), group107.getName())).isTrue();
    }

    @Test
    void existsByFacultyIdAndName_shouldReturnFalse_whenOnlyAnotherFacultyHasGroupWithThisName() {
        assertThat(groupRepository.existsByFacultyIdAndName(otherFaculty.getId(), group107.getName())).isFalse();
    }

    @Test
    void existsByFacultyIdAndName_shouldReturnFalse_whenFacultyHasNoGroupWithThisName() {
        assertThat(groupRepository.existsByFacultyIdAndName(faculty.getId(), "207")).isFalse();
    }

}
