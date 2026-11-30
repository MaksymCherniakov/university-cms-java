package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.service.university.TeacherService;
import com.university_cms.security.TestCurrentUsers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Optional;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(MyCoursesController.class)
@Import(SecurityConfig.class)
class MyCoursesControllerTest {

    private static final String USERNAME       = "teacher@university.example";
    private static final String TEACHER        = "TEACHER";
    private static final String STAFF          = "STAFF";
    private static final String MY_COURSES_URL = "/my-courses";
    private static final String LOGIN_URL      = "/login";

    private static final SubjectRow ALGORITHMS =
            new SubjectRow(3L, "ALG-101", "Algorithms", 10L, "Software Engineering");
    private static final SubjectRow DATABASES =
            new SubjectRow(4L, "DB-101", "Databases", ALGORITHMS.departmentId(), ALGORITHMS.departmentName());

    private static final String EMPTY_MESSAGE      = "You have no courses yet.";
    private static final String NO_PROFILE_MESSAGE = "Your account is not linked to a teacher profile.";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeacherService teacherService;

    @Test
    void myCourses_shouldShowCoursesOfTeacherFoundByLoggedInAccount_whenUserIsTeacher() throws Exception {

        when(teacherService.findOwnSubjects(TestCurrentUsers.ID)).thenReturn(Optional.of(List.of(ALGORITHMS, DATABASES)));

        mockMvc.perform(get(MY_COURSES_URL).with(loggedIn(TEACHER)))
                .andExpect(status().isOk())
                .andExpect(view().name(MyCoursesController.MY_COURSES_VIEW))
                .andExpect(model().attribute(MyCoursesController.COURSES_ATTRIBUTE, List.of(ALGORITHMS, DATABASES)))
                .andExpect(model().attributeDoesNotExist(MyCoursesController.NO_PROFILE_ATTRIBUTE))
                .andExpect(content().string(containsString(ALGORITHMS.code())))
                .andExpect(content().string(containsString(DATABASES.name())))
                .andExpect(content().string(containsString(DATABASES.departmentName())))
                .andExpect(content().string(not(containsString(EMPTY_MESSAGE))));

        verify(teacherService).findOwnSubjects(TestCurrentUsers.ID);

    }

    @Test
    void myCourses_shouldShowEmptyMessage_whenTeacherHasNoLessons() throws Exception {

        when(teacherService.findOwnSubjects(TestCurrentUsers.ID)).thenReturn(Optional.of(List.of()));

        mockMvc.perform(get(MY_COURSES_URL).with(loggedIn(TEACHER)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(EMPTY_MESSAGE)))
                .andExpect(content().string(not(containsString(NO_PROFILE_MESSAGE))));

    }

    @Test
    void myCourses_shouldShowMessageAboutDeanOffice_whenAccountHasNoTeacherProfile() throws Exception {

        when(teacherService.findOwnSubjects(TestCurrentUsers.ID)).thenReturn(Optional.empty());

        mockMvc.perform(get(MY_COURSES_URL).with(loggedIn(TEACHER)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(MyCoursesController.NO_PROFILE_ATTRIBUTE, true))
                .andExpect(model().attributeDoesNotExist(MyCoursesController.COURSES_ATTRIBUTE))
                .andExpect(content().string(containsString(NO_PROFILE_MESSAGE)))
                .andExpect(content().string(not(containsString(EMPTY_MESSAGE))));

    }

    @Test
    void myCourses_shouldShowCourses_whenUserIsTeacherAndStaff() throws Exception {

        when(teacherService.findOwnSubjects(TestCurrentUsers.ID)).thenReturn(Optional.of(List.of(DATABASES)));

        mockMvc.perform(get(MY_COURSES_URL).with(loggedIn(TEACHER, STAFF)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(DATABASES.code())));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "STUDENT"})
    void myCourses_shouldReturnForbiddenAndReadNothing_whenUserIsNotTeacher(String role) throws Exception {

        mockMvc.perform(get(MY_COURSES_URL).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(teacherService);

    }

    @Test
    void myCourses_shouldRedirectToLoginAndReadNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(MY_COURSES_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(teacherService);

    }

    @Test
    void myCourses_shouldShowMenuItemMyCourses_whenUserIsTeacher() throws Exception {

        when(teacherService.findOwnSubjects(TestCurrentUsers.ID)).thenReturn(Optional.of(List.of()));

        mockMvc.perform(get(MY_COURSES_URL).with(loggedIn(TEACHER)))
                .andExpect(content().string(containsString("href=\"" + MY_COURSES_URL + "\"")));

    }

    private static RequestPostProcessor loggedIn(String... roles) {
        return user(currentUser(USERNAME, roles));
    }

}
