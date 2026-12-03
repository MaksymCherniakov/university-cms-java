package com.university_cms.integration;

import com.university_cms.controller.enums.message.LessonMessage;
import com.university_cms.controller.enums.message.UserMessage;
import com.university_cms.model.enums.LessonType;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.repository.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The flows of several roles one after another, as users do them: registration, one-time password, deactivation,
 * and the lesson that STAFF creates, the student and the teacher see and the teacher cancels.
 */
class AccountFlowsIntegrationTest extends IntegrationTestBase {

    private static final String NEW_PASSWORD = "MyOwn1234";

    private static final String ONE_TIME_PASSWORD = "OneTime123";

    private final User newStaffUser = new User("Nina", "Newstaff", "new.staff@integration.example", "", new HashSet<>());

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Test
    void register_shouldCreateStudentWhoLogsInAndHasNoGroup_whenFormIsValid() throws Exception {

        mockMvc.perform(post("/register").with(csrf())
                        .param("firstName", "Maria").param("lastName", "Melnyk")
                        .param("email", "Maria.Melnyk@Integration.Example")
                        .param("password", PASSWORD).param("passwordRepeat", PASSWORD))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?registered"));

        User registered = userRepository.findByEmailWithRoles("maria.melnyk@integration.example").orElseThrow();

        assertThat(registered.getRoles()).extracting(Role::getName).containsExactly(RoleName.STUDENT.name());
        assertThat(registered.isPasswordChangeRequired()).isFalse();
        assertThat(studentRepository.findWithGroupByUserId(registered.getId())).isPresent();

        mockMvc.perform(get("/").session(login(registered)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You are not in a group yet")));

    }

    @Test
    void register_shouldShowError_whenEmailIsTakenInOtherLetters() throws Exception {

        mockMvc.perform(post("/register").with(csrf())
                        .param("firstName", "Maria").param("lastName", "Melnyk")
                        .param("email", studentUser.getEmail().toUpperCase())
                        .param("password", PASSWORD).param("passwordRepeat", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("A user with this email already exists.")));

    }

    @Test
    void createUser_shouldGiveStaffAccountThatMustChangeOneTimePassword_whenAdminCreatesStaff() throws Exception {

        mockMvc.perform(post("/admin/users/new").with(csrf()).session(login(adminUser))
                        .param("firstName", newStaffUser.getFirstName())
                        .param("lastName", newStaffUser.getLastName())
                        .param("email", newStaffUser.getEmail())
                        .param("role", RoleName.STAFF.name()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("successMessageKey", UserMessage.CREATED.getKey()));

        User created = userRepository.findByEmailWithRoles(newStaffUser.getEmail()).orElseThrow();

        assertThat(created.getRoles()).extracting(Role::getName).containsExactly(RoleName.STAFF.name());
        assertThat(created.isPasswordChangeRequired()).isTrue();

        // The one-time password is sent by email, which does not exist yet, so the test sets a known one.
        created.setPasswordHash(passwordEncoder.encode(ONE_TIME_PASSWORD));

        MockHttpSession session = login(created, ONE_TIME_PASSWORD);

        mockMvc.perform(get("/faculties").session(session))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/password"));

        mockMvc.perform(post("/password").with(csrf()).session(session)
                        .param("currentPassword", ONE_TIME_PASSWORD)
                        .param("newPassword", NEW_PASSWORD).param("newPasswordRepeat", NEW_PASSWORD))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"));

        mockMvc.perform(get("/faculties").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(post("/login").with(csrf())
                        .param("username", created.getEmail()).param("password", ONE_TIME_PASSWORD))
                .andExpect(redirectedUrl("/login?error"));

        login(created, NEW_PASSWORD);

    }

    @Test
    void createUser_shouldReturnForbidden_whenStaffCreatesUser() throws Exception {

        mockMvc.perform(post("/admin/users/new").with(csrf()).session(login(staffUser))
                        .param("firstName", newStaffUser.getFirstName())
                        .param("lastName", newStaffUser.getLastName())
                        .param("email", newStaffUser.getEmail())
                        .param("role", RoleName.ADMIN.name()))
                .andExpect(status().isForbidden());

        assertThat(userRepository.findByEmail(newStaffUser.getEmail())).isEmpty();

    }

    @Test
    void changePassword_shouldEndOtherSessionsAndKeepCurrentOne_whenUserIsLoggedInTwice() throws Exception {

        MockHttpSession currentSession = login(studentUser);
        MockHttpSession otherSession   = login(studentUser);

        mockMvc.perform(post("/password").with(csrf()).session(currentSession)
                        .param("currentPassword", PASSWORD)
                        .param("newPassword", NEW_PASSWORD).param("newPasswordRepeat", NEW_PASSWORD))
                .andExpect(redirectedUrl("/"));

        mockMvc.perform(get("/").session(currentSession))
                .andExpect(status().isOk());

        mockMvc.perform(get("/").session(otherSession))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?expired"));

    }

    @Test
    void deactivate_shouldEndSessionAndRefuseLogin_whenAdminDeactivatesStudent() throws Exception {

        MockHttpSession studentSession = login(studentUser);

        mockMvc.perform(post("/admin/users/{id}/deactivate", studentUser.getId()).with(csrf())
                        .session(login(adminUser)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("successMessageKey", UserMessage.DEACTIVATED.getKey()));

        assertThat(studentUser.isActive()).isFalse();

        mockMvc.perform(get("/").session(studentSession))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?expired"));

        mockMvc.perform(post("/login").with(csrf())
                        .param("username", studentUser.getEmail()).param("password", PASSWORD))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?error"));

    }

    @Test
    void activate_shouldLetUserLogInAgain_whenAdminActivatesDeactivatedStudent() throws Exception {

        MockHttpSession adminSession = login(adminUser);

        mockMvc.perform(post("/admin/users/{id}/deactivate", studentUser.getId()).with(csrf()).session(adminSession));
        mockMvc.perform(post("/admin/users/{id}/activate", studentUser.getId()).with(csrf()).session(adminSession))
                .andExpect(flash().attribute("successMessageKey", UserMessage.ACTIVATED.getKey()));

        assertThat(studentUser.isActive()).isTrue();

        login(studentUser);

    }

    @Test
    void deactivate_shouldRefuse_whenAdminDeactivatesOwner() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/deactivate", ownerUser.getId()).with(csrf())
                        .session(login(adminUser)))
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("errorMessageKey", UserMessage.OWNER_LOCKED.getKey()));

        assertThat(ownerUser.isActive()).isTrue();

    }

    @Test
    void deactivate_shouldRefuse_whenAdminDeactivatesThemselves() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/deactivate", adminUser.getId()).with(csrf())
                        .session(login(adminUser)))
                .andExpect(flash().attribute("errorMessageKey", UserMessage.SELF_DEACTIVATION.getKey()));

        assertThat(adminUser.isActive()).isTrue();

    }

    @Test
    void deactivate_shouldDeactivateAdmin_whenOwnerDeactivatesAdmin() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/deactivate", adminUser.getId()).with(csrf())
                        .session(login(ownerUser)))
                .andExpect(flash().attribute("successMessageKey", UserMessage.DEACTIVATED.getKey()));

        assertThat(adminUser.isActive()).isFalse();

    }

    @Test
    void deactivate_shouldRefuseUntilLessonIsCancelled_whenTeacherHasFutureLesson() throws Exception {

        MockHttpSession adminSession = login(adminUser);

        mockMvc.perform(post("/admin/users/{id}/deactivate", teacherUser.getId()).with(csrf()).session(adminSession))
                .andExpect(flash().attribute("errorMessageKey", UserMessage.TEACHER_HAS_LESSONS.getKey()));

        assertThat(teacherUser.isActive()).isTrue();

        futureLesson.setCancelled(true);
        entityManager.flush();

        mockMvc.perform(post("/admin/users/{id}/deactivate", teacherUser.getId()).with(csrf()).session(adminSession))
                .andExpect(flash().attribute("successMessageKey", UserMessage.DEACTIVATED.getKey()));

        assertThat(teacherUser.isActive()).isFalse();

    }

    @Test
    void resetPassword_shouldRequireNewPasswordAndEndSessions_whenAdminResetsPasswordOfStudent() throws Exception {

        MockHttpSession studentSession = login(studentUser);

        mockMvc.perform(post("/admin/users/{id}/reset-password", studentUser.getId()).with(csrf())
                        .session(login(adminUser)))
                .andExpect(flash().attribute("successMessageKey", UserMessage.PASSWORD_RESET.getKey()));

        assertThat(studentUser.isPasswordChangeRequired()).isTrue();

        mockMvc.perform(get("/").session(studentSession))
                .andExpect(redirectedUrl("/login?expired"));

        mockMvc.perform(post("/login").with(csrf())
                        .param("username", studentUser.getEmail()).param("password", PASSWORD))
                .andExpect(redirectedUrl("/login?error"));

    }

    @Test
    void lesson_shouldBeSeenByStudentAndTeacherAndCancelledByTeacher_whenStaffCreatesIt() throws Exception {

        mockMvc.perform(post("/lessons").with(csrf()).session(login(staffUser))
                        .param("subjectId", subject.getId().toString())
                        .param("teacherId", teacher.getId().toString())
                        .param("roomId", room.getId().toString())
                        .param("timeSlotId", secondPair.getId().toString())
                        .param("date", futureLesson.getDate().toString())
                        .param("type", LessonType.PRACTICE.name())
                        .param("groupIds", group.getId().toString()))
                .andExpect(status().isFound())
                .andExpect(flash().attribute("successMessageKey", LessonMessage.CREATED.getKey()));

        List<Lesson> lessons = lessonRepository.findAll().stream()
                .filter(lesson -> lesson.getSubject().getId().equals(subject.getId()))
                .filter(lesson -> lesson.getTimeSlot().getId().equals(secondPair.getId()))
                .filter(lesson -> lesson.getDate().equals(futureLesson.getDate()))
                .toList();

        assertThat(lessons).hasSize(1);

        Lesson created = lessons.getFirst();

        mockMvc.perform(get("/my-schedule").param("date", created.getDate().toString()).session(login(studentUser)))
                .andExpect(content().string(containsString("Practice")));

        MockHttpSession teacherSession = login(teacherUser);

        mockMvc.perform(post("/my-schedule/lessons/{id}/cancel", created.getId()).with(csrf())
                        .session(teacherSession).param("date", created.getDate().toString()))
                .andExpect(flash().attribute("successMessageKey", LessonMessage.CANCELLED.getKey()));

        assertThat(created.isCancelled()).isTrue();

        mockMvc.perform(get("/my-schedule").param("date", created.getDate().toString()).session(login(studentUser)))
                .andExpect(content().string(containsString("Cancelled")));

    }

    @Test
    void cancel_shouldRefuse_whenTeacherCancelsLessonOfAnotherTeacher() throws Exception {

        mockMvc.perform(post("/my-schedule/lessons/{id}/cancel", futureLesson.getId()).with(csrf())
                        .session(login(otherTeacherUser)))
                .andExpect(flash().attribute("errorMessageKey", LessonMessage.NOT_OWN.getKey()));

        assertThat(futureLesson.isCancelled()).isFalse();

    }

    @Test
    void lesson_shouldBeRefused_whenStaffUsesPairOfTeacherThatIsBusy() throws Exception {

        mockMvc.perform(post("/lessons").with(csrf()).session(login(staffUser))
                        .param("subjectId", subject.getId().toString())
                        .param("teacherId", teacher.getId().toString())
                        .param("roomId", room.getId().toString())
                        .param("timeSlotId", firstPair.getId().toString())
                        .param("date", futureLesson.getDate().toString())
                        .param("type", LessonType.PRACTICE.name())
                        .param("groupIds", group.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("The lesson cannot be saved")));

        assertThat(lessonRepository.findAll()).filteredOn(lesson -> lesson.getSubject().getId().equals(subject.getId()))
                .containsExactly(futureLesson);

    }

    @Test
    void cancel_shouldReturnForbidden_whenStudentCancelsLesson() throws Exception {

        mockMvc.perform(post("/my-schedule/lessons/{id}/cancel", futureLesson.getId()).with(csrf())
                        .session(login(studentUser)))
                .andExpect(status().isForbidden());

        assertThat(futureLesson.isCancelled()).isFalse();

    }

    @Test
    void restore_shouldReturnForbidden_whenStudentRestoresLesson() throws Exception {

        futureLesson.setCancelled(true);

        mockMvc.perform(post("/my-schedule/lessons/{id}/restore", futureLesson.getId()).with(csrf())
                        .session(login(studentUser)))
                .andExpect(status().isForbidden());

        assertThat(futureLesson.isCancelled()).isTrue();

    }

}
