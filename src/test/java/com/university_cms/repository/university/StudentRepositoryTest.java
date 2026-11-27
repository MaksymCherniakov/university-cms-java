package com.university_cms.repository.university;

import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.User;
import com.university_cms.service.university.StudentService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.HashSet;
import java.util.List;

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
    private final Student savchenkoTaras  = student("Taras", "Savchenko");

    private final Pageable firstPageOfTwo   = PageRequest.of(0, 2, StudentService.SORT);
    private final Pageable allOnOnePage     = PageRequest.of(0, Integer.MAX_VALUE, StudentService.SORT);

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void saveTestData() {

        persistAll(faculty, group107, group207, group307);

        savchenkoTaras.getUser().setActive(false);

        Student[] students = {shevchenkoOlena, bondarAndrii, bondarIryna, kovalenkoPetro, melnykMaria, savchenkoTaras};

        for (Student student : students) {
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

    @Test
    void findAllActiveNotInGroup_shouldReturnStudentsOfOtherGroupsAndWithoutGroupButNotOfThisGroup_whenGroupHasStudents() {

        List<Student> candidates = studentRepository.findAllActiveNotInGroup(group107.getId());

        assertThat(candidates).containsSubsequence(kovalenkoPetro, melnykMaria)
            .doesNotContain(shevchenkoOlena, bondarAndrii, bondarIryna);

    }

    @Test
    void findAllActiveNotInGroup_shouldReturnEveryActiveStudentSortedByName_whenGroupHasNoStudents() {

        assertThat(studentRepository.findAllActiveNotInGroup(group307.getId()))
                .containsSubsequence(bondarAndrii, bondarIryna, kovalenkoPetro, melnykMaria, shevchenkoOlena);

    }

    @Test
    void findAllActiveNotInGroup_shouldNotReturnDeactivatedStudent_whenStudentHasNoGroup() {

        assertThat(studentRepository.findAllActiveNotInGroup(group107.getId()))
                .doesNotContain(savchenkoTaras);

    }

    @Test
    void findAllActiveNotInGroup_shouldLoadUserGroupAndFacultyTogetherWithStudent_whenStudentIsInAnotherGroup() {

        entityManager.flush();
        entityManager.clear();

        Student foundStudent = studentRepository.findAllActiveNotInGroup(group107.getId()).stream()
                .filter(candidate -> candidate.equals(kovalenkoPetro))
                .findFirst()
                .orElseThrow();
        var persistenceUnitUtil = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();

        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "user")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "group")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundStudent.getGroup(), "faculty")).isTrue();

    }

    @Test
    void findWithUserAndGroupById_shouldLoadUserAndGroupTogetherWithStudent_whenStudentIsInGroup() {

        entityManager.flush();
        entityManager.clear();

        Student foundStudent = studentRepository.findWithUserAndGroupById(shevchenkoOlena.getId()).orElseThrow();
        var persistenceUnitUtil = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();

        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "user")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "group")).isTrue();
        assertThat(foundStudent.getGroup()).isEqualTo(group107);

    }

    @Test
    void findPageByGroupId_shouldReturnFirstStudentsOfGroupSortedByNameAndCountAllOfThem_whenGroupHasMoreStudentsThanPageSize() {

        Page<Student> firstPage = studentRepository.findPageByGroupId(group107.getId(), firstPageOfTwo);

        assertThat(firstPage.getContent()).containsExactly(bondarAndrii, bondarIryna);
        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);

    }

    @Test
    void findPageByGroupId_shouldReturnRestOfStudents_whenSecondPageIsRequested() {

        assertThat(studentRepository.findPageByGroupId(group107.getId(), firstPageOfTwo.next()).getContent())
                .containsExactly(shevchenkoOlena);

    }

    @Test
    void findPageByGroupId_shouldReturnEmptyPage_whenGroupHasNoStudents() {

        Page<Student> page = studentRepository.findPageByGroupId(group307.getId(), firstPageOfTwo);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();

    }

    @Test
    void findPageByGroupId_shouldLoadUserGroupAndFacultyTogetherWithStudent_whenGroupHasStudents() {

        entityManager.flush();
        entityManager.clear();

        Student foundStudent = studentRepository.findPageByGroupId(group207.getId(), firstPageOfTwo).getContent()
                .getFirst();
        var persistenceUnitUtil = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();

        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "user")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "group")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundStudent.getGroup(), "faculty")).isTrue();

    }

    @Test
    void findPageWithoutGroup_shouldReturnStudentsWithoutGroupSortedByName_whenSomeStudentsHaveNoGroup() {

        List<Student> students = studentRepository.findPageWithoutGroup(allOnOnePage).getContent();

        assertThat(students).containsSubsequence(melnykMaria, savchenkoTaras)
                .doesNotContain(shevchenkoOlena, bondarAndrii, bondarIryna, kovalenkoPetro);

    }

    @Test
    void findPageWithoutGroup_shouldLoadUserTogetherWithStudent_whenStudentHasNoGroup() {

        entityManager.flush();
        entityManager.clear();

        Student foundStudent = studentRepository.findPageWithoutGroup(allOnOnePage).getContent().stream()
                .filter(melnykMaria::equals)
                .findFirst()
                .orElseThrow();

        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil().isLoaded(foundStudent, "user"))
                .isTrue();

    }

    @Test
    void findAll_shouldReturnPageSizeStudentsAndCountAllStudents_whenPageIsRequested() {

        Page<Student> firstPage = studentRepository.findAll(firstPageOfTwo);

        assertThat(firstPage.getContent()).hasSize(firstPageOfTwo.getPageSize());
        assertThat(firstPage.getTotalElements()).isEqualTo(studentRepository.count());

    }

    @Test
    void findAll_shouldReturnStudentsOfAllGroupsAndWithoutGroupSortedByName_whenAllFitOnOnePage() {

        assertThat(studentRepository.findAll(allOnOnePage).getContent())
                .containsSubsequence(bondarAndrii, bondarIryna, kovalenkoPetro, melnykMaria, savchenkoTaras,
                        shevchenkoOlena);

    }

    @Test
    void findAll_shouldLoadUserGroupAndFacultyTogetherWithStudent_whenStudentIsInGroup() {

        entityManager.flush();
        entityManager.clear();

        Student foundStudent = studentRepository.findAll(allOnOnePage).getContent().stream()
                .filter(kovalenkoPetro::equals)
                .findFirst()
                .orElseThrow();
        var persistenceUnitUtil = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();

        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "user")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "group")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundStudent.getGroup(), "faculty")).isTrue();

    }

    @Test
    void findWithGroupByUserEmail_shouldLoadGroupAndFacultyTogetherWithStudent_whenStudentIsInGroup() {

        entityManager.flush();
        entityManager.clear();

        Student foundStudent = studentRepository.findWithGroupByUserEmail(kovalenkoPetro.getUser().getEmail())
                .orElseThrow();
        var persistenceUnitUtil = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();

        assertThat(foundStudent).isEqualTo(kovalenkoPetro);
        assertThat(persistenceUnitUtil.isLoaded(foundStudent, "group")).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(foundStudent.getGroup(), "faculty")).isTrue();
        assertThat(foundStudent.getGroup()).isEqualTo(group207);

    }

    @Test
    void findWithGroupByUserEmail_shouldFindStudent_whenEmailIsGivenInOtherLetters() {

        String emailInCapitals = kovalenkoPetro.getUser().getEmail().toUpperCase();

        assertThat(studentRepository.findWithGroupByUserEmail(emailInCapitals)).contains(kovalenkoPetro);

    }

    @Test
    void findWithGroupByUserEmail_shouldReturnStudentWithoutGroup_whenStudentHasNoGroup() {

        assertThat(studentRepository.findWithGroupByUserEmail(melnykMaria.getUser().getEmail()))
                .hasValueSatisfying(student -> assertThat(student.getGroup()).isNull());

    }

    @Test
    void findWithGroupByUserEmail_shouldReturnEmpty_whenNoStudentHasThisEmail() {

        assertThat(studentRepository.findWithGroupByUserEmail("nobody@test.example")).isEmpty();

    }

    @Test
    void existsByGroupId_shouldReturnTrue_whenGroupHasStudents() {
        assertThat(studentRepository.existsByGroupId(group107.getId())).isTrue();
    }

    @Test
    void existsByGroupId_shouldReturnFalse_whenGroupHasNoStudents() {
        assertThat(studentRepository.existsByGroupId(group307.getId())).isFalse();
    }

    @Test
    void findWithUserAndGroupById_shouldReturnStudentWithoutGroup_whenStudentHasNoGroup() {

        assertThat(studentRepository.findWithUserAndGroupById(melnykMaria.getId()))
                .hasValueSatisfying(student -> assertThat(student.getGroup()).isNull());

    }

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
