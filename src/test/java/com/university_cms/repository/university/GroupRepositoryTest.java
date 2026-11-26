package com.university_cms.repository.university;

import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs on the PostgreSQL from application.yaml (no embedded database). Every test runs in a transaction that is
 * rolled back at the end, so the test data does not stay in the database.
 * <p>
 * The name of a group is unique only inside a faculty, and the database checks it: the service does not ask before
 * saving, it converts the error of the constraint. The tests check the constraint itself and its name, which the
 * service knows.
 * <p>
 * The test data: two groups of one faculty and a second faculty without groups. JUnit creates a new instance of the
 * class for every test, so the fields below are new objects in every test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class GroupRepositoryTest {

    private final String nameConstraint = "uq_student_groups_faculty_name";

    private final Faculty faculty      = new Faculty("Test faculty", "TST");
    private final Faculty otherFaculty = new Faculty("Other faculty", "OTH");

    private final Group group107 = new Group("107", faculty);
    private final Group group207 = new Group("207", faculty);

    private final Sort byFacultyAndName = Sort.by("faculty.shortName", "name");

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void saveTestData() {

        entityManager.persist(faculty);
        entityManager.persist(otherFaculty);
        entityManager.persist(group107);
        entityManager.persist(group207);

    }

    @Test
    void saveAndFlush_shouldThrowDataIntegrityViolationExceptionWithNameOfConstraint_whenFacultyHasGroupWithThisName() {

        Group duplicate = new Group(group107.getName(), faculty);

        assertThatThrownBy(() -> groupRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining(nameConstraint);

    }

    @Test
    void saveAndFlush_shouldSaveGroup_whenOnlyAnotherFacultyHasGroupWithThisName() {

        Group sameNameInOtherFaculty = new Group(group107.getName(), otherFaculty);

        assertThat(groupRepository.saveAndFlush(sameNameInOtherFaculty).getId()).isNotNull();

    }

    @Test
    void flush_shouldThrowDataIntegrityViolationExceptionWithNameOfConstraint_whenGroupIsRenamedToNameOfAnotherGroup() {

        group207.setName(group107.getName());

        assertThatThrownBy(() -> groupRepository.flush())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining(nameConstraint);

    }

    @Test
    void flush_shouldNotThrow_whenGroupKeepsItsOwnName() {

        group107.setName(group107.getName());

        assertThatCode(() -> groupRepository.flush()).doesNotThrowAnyException();

    }

    @Test
    void findAllWithFacultyBy_shouldReturnGroupsInGivenOrder_whenGroupsExist() {

        assertThat(groupRepository.findAllWithFacultyBy(byFacultyAndName))
                .containsSubsequence(group107, group207);

    }

    @Test
    void findAllWithFacultyBy_shouldLoadFacultyButNotStudents_whenGroupsExist() {

        entityManager.flush();
        entityManager.clear();

        Group foundGroup = groupRepository.findAllWithFacultyBy(byFacultyAndName).stream()
                .filter(group107::equals)
                .findFirst()
                .orElseThrow();
        var persistenceUnitUtil = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();

        assertThat(persistenceUnitUtil.isLoaded(foundGroup, "faculty")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundGroup, "students")).isFalse();

    }

}
