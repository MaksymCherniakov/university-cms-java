package com.university_cms.service.university;

import com.university_cms.dto.form.university.StudentForm;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.service.user.RoleService;
import com.university_cms.service.user.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks on the real PostgreSQL that creating a student saves the account, the role and the group together, and that
 * the error of the unique email is converted by the service: the service does not ask the database before saving, so
 * only the database can tell that the email is taken. Every test runs in a transaction that is rolled back at the end.
 * <p>
 * The role STUDENT comes from the migrations. JUnit creates a new instance of the class for every test, so the fields
 * below are new objects in every test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({StudentService.class, UserService.class, RoleService.class, BCryptPasswordEncoder.class})
class StudentServiceDatabaseTest {

    private static final String BCRYPT_PREFIX = "$2a$";

    private final Faculty faculty  = new Faculty("Test faculty", "TST");
    private final Group   group107 = new Group("107", faculty);

    private final User existingUser = new User("Olena", "Shevchenko", "olena.shevchenko@test.example", "hash",
            new HashSet<>());

    private final User newAccount = new User("Maria", "Melnyk", "maria.melnyk@test.example", "hash", new HashSet<>());

    private final User    accountToChange = new User("Petro", "Bondar", "petro.bondar@test.example", "hash",
            new HashSet<>());
    private final Student studentToChange = new Student(accountToChange);

    @Autowired
    private StudentService studentService;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void saveTestData() {

        entityManager.persist(faculty);
        entityManager.persist(group107);
        entityManager.persist(existingUser);
        entityManager.persist(accountToChange);
        entityManager.persist(studentToChange);

    }

    @Test
    void update_shouldSaveNewNames_whenStudentKeepsOwnEmailInOtherLetters() {

        StudentForm form = studentForm(accountToChange.getEmail().toUpperCase(), null);

        studentService.update(studentToChange.getId(), form);

        entityManager.clear();

        User savedUser = studentRepository.findWithUserAndGroupById(studentToChange.getId()).orElseThrow().getUser();

        assertThat(savedUser.getFirstName()).isEqualTo(newAccount.getFirstName());
        assertThat(savedUser.getLastName()).isEqualTo(newAccount.getLastName());
        assertThat(savedUser.getEmail()).isEqualTo(accountToChange.getEmail());

    }

    @Test
    void update_shouldThrowEmailTakenException_whenEmailBelongsToAnotherUser() {

        StudentForm form = studentForm(existingUser.getEmail(), null);
        Long id = studentToChange.getId();

        assertThatThrownBy(() -> studentService.update(id, form))
                .isInstanceOf(EmailTakenException.class);

    }

    @Test
    void create_shouldSaveAccountWithRoleStudentAndOneTimePasswordInGroup_whenGroupIsChosen() {

        StudentForm form = studentForm(newAccount.getEmail(), group107.getId());

        Long studentId = studentService.create(form).getId();

        entityManager.flush();
        entityManager.clear();

        Student savedStudent = studentRepository.findWithUserAndGroupById(studentId).orElseThrow();
        User savedUser = savedStudent.getUser();

        assertThat(savedUser.getEmail()).isEqualTo(newAccount.getEmail());
        assertThat(savedUser.getRoles()).extracting(Role::getName).containsExactly(RoleName.STUDENT.name());
        assertThat(savedUser.isPasswordChangeRequired()).isTrue();
        assertThat(savedUser.getPasswordHash()).startsWith(BCRYPT_PREFIX);
        assertThat(savedStudent.getGroup()).isEqualTo(group107);

    }

    @Test
    void create_shouldThrowEmailTakenException_whenUserWithThisEmailInOtherLettersExists() {

        StudentForm form = studentForm(existingUser.getEmail().toUpperCase(), null);

        assertThatThrownBy(() -> studentService.create(form))
                .isInstanceOf(EmailTakenException.class);

    }

    private StudentForm studentForm(String email, Long groupId) {

        StudentForm form = new StudentForm();
        form.setFirstName(newAccount.getFirstName());
        form.setLastName(newAccount.getLastName());
        form.setEmail(email);
        form.setGroupId(groupId);

        return form;

    }

}
