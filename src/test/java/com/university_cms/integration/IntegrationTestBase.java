package com.university_cms.integration;

import com.university_cms.model.enums.LessonType;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.TimeSlotRepository;
import com.university_cms.service.user.RoleService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole application on the real PostgreSQL: real login with a form, real services and real templates, without
 * mocks. Every test runs in a transaction that is rolled back at the end, so the test data does not stay in the
 * database. JUnit creates a new instance of the class for every test, so the fields below are new objects in every
 * test.
 * <p>
 * The test data: one user for every role (the OWNER is a test user too, because the OWNER of the migration may not
 * exist), a student in a group, two teachers and one lesson of the first teacher for the group, 30 days from today.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class IntegrationTestBase {

    protected static final String PASSWORD = "Secret123";

    protected final Faculty    faculty    = new Faculty("Integration faculty", "ITF");
    protected final Department department = new Department("Integration department", faculty);
    protected final Group      group      = new Group("107", faculty);
    protected final Subject    subject    = new Subject("Integration databases", "ITG-101", department);
    protected final Room       room       = new Room("Integration building", "I-1", 30);

    protected final User studentUser      = newUser("Stella", "Student", "student@integration.example");
    protected final User teacherUser      = newUser("Taras", "Teacher", "teacher@integration.example");
    protected final User otherTeacherUser = newUser("Olha", "Other", "other.teacher@integration.example");
    protected final User staffUser        = newUser("Sofia", "Staff", "staff@integration.example");
    protected final User adminUser        = newUser("Adam", "Admin", "admin@integration.example");
    protected final User ownerUser        = newUser("Oleh", "Owner", "owner@integration.example");

    protected final Student student      = new Student(studentUser);
    protected final Teacher teacher      = new Teacher(teacherUser, department);
    protected final Teacher otherTeacher = new Teacher(otherTeacherUser, department);

    protected final Lesson futureLesson = new Lesson(subject, teacher, room, null, LocalDate.now().plusDays(30),
            LessonType.LECTURE, new HashSet<>(Set.of(group)));

    protected TimeSlot firstPair;
    protected TimeSlot secondPair;

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected EntityManager entityManager;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    private RoleService roleService;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @BeforeEach
    void saveTestData() {

        String passwordHash = passwordEncoder.encode(PASSWORD);

        giveRole(studentUser, RoleName.STUDENT, passwordHash);
        giveRole(teacherUser, RoleName.TEACHER, passwordHash);
        giveRole(otherTeacherUser, RoleName.TEACHER, passwordHash);
        giveRole(staffUser, RoleName.STAFF, passwordHash);
        giveRole(adminUser, RoleName.ADMIN, passwordHash);
        giveRole(ownerUser, RoleName.OWNER, passwordHash);

        firstPair  = timeSlotRepository.findAllOrderedByPairNumber().get(0);
        secondPair = timeSlotRepository.findAllOrderedByPairNumber().get(1);
        futureLesson.setTimeSlot(firstPair);

        persistAll(faculty, department, group, subject, room, studentUser, teacherUser, otherTeacherUser, staffUser,
                adminUser, ownerUser, student, teacher, otherTeacher);

        group.addStudent(student);

        persistAll(futureLesson);

        entityManager.flush();

    }

    protected MockHttpSession login(User user, String password) throws Exception {

        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("username", user.getEmail())
                        .param("password", password))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"))
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession(false);

    }

    protected MockHttpSession login(User user) throws Exception {
        return login(user, PASSWORD);
    }

    private void giveRole(User user, RoleName roleName, String passwordHash) {
        user.setPasswordHash(passwordHash);
        user.getRoles().add(roleService.findByName(roleName.name()));
    }

    private void persistAll(Object... entities) {
        for (Object entity : entities) {
            entityManager.persist(entity);
        }
    }

    private static User newUser(String firstName, String lastName, String email) {
        return new User(firstName, lastName, email, "", new HashSet<>());
    }

}
