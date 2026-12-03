package com.university_cms.controller.schedule;

import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.service.schedule.LessonService;
import com.university_cms.service.schedule.RoomService;
import com.university_cms.service.schedule.ScheduleView;
import com.university_cms.service.schedule.TimeSlotService;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.SubjectService;
import com.university_cms.service.university.TeacherService;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.user.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.time.LocalDate;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringJUnitConfig(classes = {LessonController.class, CurrentDate.class,
        LessonControllerSecurityTest.MethodSecurityConfig.class})
class LessonControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private static final String USERNAME = "user@university.example";

    private static final Long      LESSON_ID = 5L;
    private static final LocalDate DATE      = LocalDate.of(2026, 12, 7);

    private final Model                      model              = new ExtendedModelMap();
    private final RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();
    private final LessonForm                 form               = new LessonForm();
    private final BindingResult              bindingResult      = new BeanPropertyBindingResult(form, "lessonForm");

    @MockitoBean
    private LessonService lessonService;

    @MockitoBean
    private SubjectService subjectService;

    @MockitoBean
    private TeacherService teacherService;

    @MockitoBean
    private RoomService roomService;

    @MockitoBean
    private TimeSlotService timeSlotService;

    @MockitoBean
    private GroupService groupService;

    @Autowired
    private LessonController lessonController;

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void everyMethod_shouldThrowAccessDeniedExceptionAndDoNothing_whenUserIsTeacherOrStudent(String role) {

        CurrentUser currentUser = loginWithRole(role);

        assertThatThrownBy(() -> lessonController.list(DATE, ScheduleView.DAY, model, currentUser))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> lessonController.create(form, bindingResult, ScheduleView.DAY, model,
                redirectAttributes, currentUser)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> lessonController.update(LESSON_ID, form, bindingResult, ScheduleView.DAY, model,
                redirectAttributes, currentUser)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> lessonController.cancel(LESSON_ID, DATE, ScheduleView.DAY, redirectAttributes,
                currentUser)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> lessonController.restore(LESSON_ID, DATE, ScheduleView.DAY, model,
                redirectAttributes, currentUser)).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(lessonService);

    }

    @Test
    @WithAnonymousUser
    void list_shouldThrowAccessDeniedExceptionAndReadNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> lessonController.list(DATE, ScheduleView.DAY, model, null))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(lessonService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN", "OWNER"})
    void everyMethod_shouldBeAllowed_whenUserIsStaffAdminOrOwner(String role) {

        CurrentUser currentUser = loginWithRole(role);

        assertThatCode(() -> lessonController.list(DATE, ScheduleView.DAY, model, currentUser))
                .doesNotThrowAnyException();
        assertThatCode(() -> lessonController.cancel(LESSON_ID, DATE, ScheduleView.DAY, redirectAttributes,
                currentUser)).doesNotThrowAnyException();
        assertThatCode(() -> lessonController.restore(LESSON_ID, DATE, ScheduleView.DAY, model,
                redirectAttributes, currentUser)).doesNotThrowAnyException();

    }

    private static CurrentUser loginWithRole(String role) {

        CurrentUser currentUser = currentUser(USERNAME, role);
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                currentUser, currentUser.getPassword(), currentUser.getAuthorities()));

        return currentUser;

    }

}
