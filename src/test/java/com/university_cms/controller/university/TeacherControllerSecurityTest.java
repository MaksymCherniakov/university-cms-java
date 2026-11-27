package com.university_cms.controller.university;

import com.university_cms.service.university.TeacherService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;

/**
 * Checks the annotations of access on the methods of TeacherController (method security, the second line of defence
 * after the URL rules). The methods are called directly, so the URL rules of SecurityConfig do not answer instead of
 * the annotations. The controller is a Spring bean with a security proxy; the service is a mock.
 */
@SpringJUnitConfig(classes = {TeacherController.class, TeacherControllerSecurityTest.MethodSecurityConfig.class})
class TeacherControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    private final Long teacherId = 1L;

    private final Model model = new ExtendedModelMap();

    @MockitoBean
    private TeacherService teacherService;

    @Autowired
    private TeacherController teacherController;

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void list_shouldBeAllowed_whenUserHasAnyRole(String role) {

        loginWithRole(role);

        assertThatCode(() -> teacherController.list(model)).doesNotThrowAnyException();

        verify(teacherService).findAllRows();

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void details_shouldBeAllowed_whenUserHasAnyRole(String role) {

        loginWithRole(role);

        assertThatCode(() -> teacherController.details(teacherId, model)).doesNotThrowAnyException();

        verify(teacherService).findWithSubjects(teacherId);

    }

    private static void loginWithRole(String role) {
        TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "test", "password", AuthorityUtils.createAuthorityList("ROLE_" + role)));
    }

}
