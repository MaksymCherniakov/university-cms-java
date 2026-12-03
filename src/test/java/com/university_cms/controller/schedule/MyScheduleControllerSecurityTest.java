package com.university_cms.controller.schedule;

import com.university_cms.service.schedule.LessonService;
import com.university_cms.service.schedule.ScheduleService;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.schedule.ScheduleView;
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

import java.time.LocalDate;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringJUnitConfig(classes = {MyScheduleController.class, CurrentDate.class,
        MyScheduleControllerSecurityTest.MethodSecurityConfig.class})
class MyScheduleControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private static final String USERNAME = "user@university.example";

    private static final LocalDate DATE = LocalDate.of(2026, 12, 7);

    private final Model model = new ExtendedModelMap();

    @MockitoBean
    private ScheduleService scheduleService;

    @MockitoBean
    private LessonService lessonService;

    @Autowired
    private MyScheduleController myScheduleController;

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void mySchedule_shouldThrowAccessDeniedExceptionAndReadNothing_whenUserIsNotStudentAndNotTeacher(String role) {

        CurrentUser currentUser = loginWithRole(role);

        assertThatThrownBy(() -> myScheduleController.mySchedule(DATE, ScheduleView.DAY, model, currentUser))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(scheduleService);

    }

    @Test
    @WithAnonymousUser
    void mySchedule_shouldThrowAccessDeniedExceptionAndReadNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> myScheduleController.mySchedule(DATE, ScheduleView.DAY, model, null))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(scheduleService);

    }

    @Test
    void mySchedule_shouldBeAllowed_whenUserIsStudent() {

        CurrentUser currentUser = loginWithRole("STUDENT");

        assertThatCode(() -> myScheduleController.mySchedule(DATE, ScheduleView.DAY, model, currentUser))
                .doesNotThrowAnyException();

        verify(scheduleService).findStudentSchedule(currentUser.getId(), DATE, ScheduleView.DAY);

    }

    @Test
    void mySchedule_shouldBeAllowed_whenUserIsTeacher() {

        CurrentUser currentUser = loginWithRole("TEACHER");

        assertThatCode(() -> myScheduleController.mySchedule(DATE, ScheduleView.MONTH, model, currentUser))
                .doesNotThrowAnyException();

        verify(scheduleService).findTeacherSchedule(currentUser.getId(), DATE, ScheduleView.MONTH);

    }

    private static CurrentUser loginWithRole(String role) {

        CurrentUser currentUser = currentUser(USERNAME, role);
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                currentUser, currentUser.getPassword(), currentUser.getAuthorities()));

        return currentUser;

    }

}
