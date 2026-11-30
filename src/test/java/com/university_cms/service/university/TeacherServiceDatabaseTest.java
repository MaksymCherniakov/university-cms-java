package com.university_cms.service.university;

import com.university_cms.exception.university.TeacherHasLessonsException;
import com.university_cms.model.enums.LessonType;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.User;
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

import java.time.LocalDate;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TeacherService.class, UserService.class, RoleService.class, BCryptPasswordEncoder.class})
class TeacherServiceDatabaseTest {

    private static final LocalDate LESSON_DATE = LocalDate.of(2030, 9, 2);

    private final Faculty   faculty    = new Faculty("Test faculty", "TST");
    private final Department department = new Department("Test department", faculty);
    private final User       account    = new User("Ivan", "Petrenko", "ivan.petrenko@test.example", "hash",
            new HashSet<>());
    private final Teacher    teacher    = new Teacher(account, department);

    private final Room    room      = new Room("Test building", "T-1", 30);
    private final Subject databases = new Subject("Databases", "DB-101", department);

    @Autowired
    private TeacherService teacherService;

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
        entityManager.persist(room);
        entityManager.persist(databases);

        timeSlot = entityManager.createQuery("SELECT timeSlot FROM TimeSlot timeSlot", TimeSlot.class)
                .setMaxResults(1)
                .getSingleResult();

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

}
