package com.university_cms.controller.university;

import com.university_cms.service.university.TeacherService;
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

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringJUnitConfig(classes = {MyCoursesController.class, MyCoursesControllerSecurityTest.MethodSecurityConfig.class})
class MyCoursesControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private static final String USERNAME = "teacher@university.example";

    private final Model model = new ExtendedModelMap();

    @MockitoBean
    private TeacherService teacherService;

    @Autowired
    private MyCoursesController myCoursesController;

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "STUDENT"})
    void myCourses_shouldThrowAccessDeniedExceptionAndReadNothing_whenUserIsNotTeacher(String role) {

        CurrentUser currentUser = loginWithRole(role);

        assertThatThrownBy(() -> myCoursesController.myCourses(model, currentUser))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(teacherService);

    }

    @Test
    @WithAnonymousUser
    void myCourses_shouldThrowAccessDeniedExceptionAndReadNothing_whenUserIsAnonymous() {

        assertThatThrownBy(() -> myCoursesController.myCourses(model, null))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(teacherService);

    }

    @Test
    void myCourses_shouldBeAllowed_whenUserIsTeacher() {

        CurrentUser currentUser = loginWithRole("TEACHER");

        assertThatCode(() -> myCoursesController.myCourses(model, currentUser)).doesNotThrowAnyException();

        verify(teacherService).findOwnSubjects(currentUser.getId());

    }

    private static CurrentUser loginWithRole(String role) {

        CurrentUser currentUser = currentUser(USERNAME, role);
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                currentUser, currentUser.getPassword(), currentUser.getAuthorities()));

        return currentUser;

    }

}
