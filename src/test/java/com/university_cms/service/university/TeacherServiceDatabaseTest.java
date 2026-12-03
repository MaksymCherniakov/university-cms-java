package com.university_cms.service.university;

import com.university_cms.dto.form.university.TeacherForm;
import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.exception.university.TeacherHasLessonsException;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.model.enums.LessonType;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.TeacherRepository;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.user.RoleService;
import com.university_cms.service.user.UserService;
import com.university_cms.service.user.UserSessionService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TeacherService.class, UserService.class, RoleService.class, BCryptPasswordEncoder.class,
        UserSessionService.class, SessionRegistryImpl.class, CurrentDate.class})
class TeacherServiceDatabaseTest {

    private static final LocalDate LESSON_DATE   = LocalDate.of(2030, 9, 2);
    private static final String    BCRYPT_PREFIX = "$2a$";

    private final Faculty   faculty    = new Faculty("Test faculty", "TST");
    private final Department department = new Department("Test department", faculty);
    private final User       account    = new User("Ivan", "Petrenko", "ivan.petrenko@test.example", "hash",
            new HashSet<>());
    private final Teacher    teacher    = new Teacher(account, department);

    private final User    inactiveAccount = new User("Petro", "Inactive", "petro.inactive@test.example", "hash",
            new HashSet<>());
    private final Teacher inactiveTeacher = new Teacher(inactiveAccount, department);

    private final Room    room      = new Room("Test building", "T-1", 30);
    private final Subject databases = new Subject("Databases", "DB-101", department);

    private final Department finance = new Department("Test finance", faculty);

    private final User existingUser = new User("Olena", "Shevchenko", "olena.shevchenko@test.example", "hash",
            new HashSet<>());

    private final User newAccount = new User("Maria", "Melnyk", "maria.melnyk@test.example", "hash", new HashSet<>());

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private RoleService roleService;

    @Autowired
    private EntityManager entityManager;

    private TimeSlot timeSlot;

    @BeforeEach
    void saveTestData() {

        account.getRoles().add(roleService.findByName(RoleName.TEACHER.name()));

        entityManager.persist(faculty);
        entityManager.persist(department);
        entityManager.persist(account);
        entityManager.persist(teacher);

        inactiveAccount.setActive(false);
        entityManager.persist(inactiveAccount);
        entityManager.persist(inactiveTeacher);

        entityManager.persist(room);
        entityManager.persist(databases);
        entityManager.persist(finance);
        entityManager.persist(existingUser);

        timeSlot = entityManager.createQuery("SELECT timeSlot FROM TimeSlot timeSlot", TimeSlot.class)
                .setMaxResults(1)
                .getSingleResult();

    }

    @Test
    void findActiveRows_shouldReturnTeacherWithActiveAccountAndSkipDeactivatedTeacher_whenBothExist() {

        assertThat(teacherService.findActiveRows())
                .extracting(TeacherRow::id)
                .contains(teacher.getId())
                .doesNotContain(inactiveTeacher.getId());

    }

    @Test
    void create_shouldSaveAccountWithRoleTeacherAndOneTimePasswordInDepartment_whenFormIsValid() {

        TeacherForm form = teacherForm(newAccount.getEmail(), finance.getId());

        Long teacherId = teacherService.create(form).getId();

        entityManager.flush();
        entityManager.clear();

        Teacher savedTeacher = teacherRepository.findWithUserAndDepartmentById(teacherId).orElseThrow();
        User    savedUser    = savedTeacher.getUser();

        assertThat(savedUser.getFirstName()).isEqualTo(newAccount.getFirstName());
        assertThat(savedUser.getLastName()).isEqualTo(newAccount.getLastName());
        assertThat(savedUser.getEmail()).isEqualTo(newAccount.getEmail());
        assertThat(savedUser.getRoles()).extracting(Role::getName).containsExactly(RoleName.TEACHER.name());
        assertThat(savedUser.isPasswordChangeRequired()).isTrue();
        assertThat(savedUser.getPasswordHash()).startsWith(BCRYPT_PREFIX);
        assertThat(savedTeacher.getDepartment()).isEqualTo(finance);

    }

    @Test
    void create_shouldThrowEmailTakenException_whenUserWithThisEmailInOtherLettersExists() {

        TeacherForm form = teacherForm(existingUser.getEmail().toUpperCase(), finance.getId());

        assertThatThrownBy(() -> teacherService.create(form))
                .isInstanceOf(EmailTakenException.class);

    }

    @Test
    void update_shouldSaveNewNamesAndDepartment_whenTeacherKeepsOwnEmailInOtherLetters() {

        TeacherForm form = teacherForm(account.getEmail().toUpperCase(), finance.getId());

        teacherService.update(teacher.getId(), form);

        entityManager.flush();
        entityManager.clear();

        Teacher savedTeacher = teacherRepository.findWithUserAndDepartmentById(teacher.getId()).orElseThrow();
        User    savedUser    = savedTeacher.getUser();

        assertThat(savedUser.getFirstName()).isEqualTo(newAccount.getFirstName());
        assertThat(savedUser.getLastName()).isEqualTo(newAccount.getLastName());
        assertThat(savedUser.getEmail()).isEqualTo(account.getEmail());
        assertThat(savedTeacher.getDepartment()).isEqualTo(finance);

    }

    @Test
    void update_shouldThrowEmailTakenException_whenEmailBelongsToAnotherUser() {

        TeacherForm form = teacherForm(existingUser.getEmail(), finance.getId());
        Long id = teacher.getId();

        assertThatThrownBy(() -> teacherService.update(id, form))
                .isInstanceOf(EmailTakenException.class);

    }

    @Test
    void delete_shouldDeleteTeacherAccountAndRolesButKeepDepartment_whenTeacherHasNoLessons() {

        Long teacherId = teacher.getId();
        Long accountId = account.getId();

        teacherService.delete(teacherId);

        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(Teacher.class, teacherId)).isNull();
        assertThat(entityManager.find(User.class, accountId)).isNull();
        assertThat(countRolesOfUser(accountId)).isZero();
        assertThat(entityManager.find(Department.class, department.getId())).isNotNull();

    }

    @Test
    void delete_shouldKeepTeacherAndAccount_whenTeacherHasLessons() {

        entityManager.persist(new Lesson(databases, teacher, room, timeSlot, LESSON_DATE, LessonType.LECTURE,
                new HashSet<>()));
        entityManager.flush();

        Long teacherId = teacher.getId();

        assertThatThrownBy(() -> teacherService.delete(teacherId))
                .isInstanceOf(TeacherHasLessonsException.class);

        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(Teacher.class, teacherId)).isNotNull();
        assertThat(entityManager.find(User.class, account.getId())).isNotNull();

    }

    private long countRolesOfUser(Long userId) {
        return (Long) entityManager.createNativeQuery("""
                        SELECT COUNT(*)
                        FROM user_roles
                        WHERE user_id = :userId
                        """, Long.class)
                .setParameter("userId", userId)
                .getSingleResult();
    }

    private TeacherForm teacherForm(String email, Long departmentId) {

        TeacherForm form = new TeacherForm();
        form.setFirstName(newAccount.getFirstName());
        form.setLastName(newAccount.getLastName());
        form.setEmail(email);
        form.setDepartmentId(departmentId);

        return form;

    }

}
