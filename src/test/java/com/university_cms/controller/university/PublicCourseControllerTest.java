package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.PublicCourseRow;
import com.university_cms.service.university.SubjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(PublicCourseController.class)
@Import(SecurityConfig.class)
class PublicCourseControllerTest {

    private static final String USERNAME = "test";

    private static final String COURSES_URL  = "/courses";
    private static final String SUBJECTS_URL = "/subjects";
    private static final String LOGIN_URL    = "/login";

    private static final PublicCourseRow DATABASES  = new PublicCourseRow("DB-101", "Databases", "Software Engineering");
    private static final PublicCourseRow ACCOUNTING = new PublicCourseRow("ACC-201", "Accounting", "Finance");

    private static final String EMPTY_MESSAGE = "There are no courses yet.";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SubjectService subjectService;

    @Test
    void list_shouldReturnListViewWithCourses_whenUserIsAnonymous() throws Exception {

        when(subjectService.findAllPublicCourses()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get(COURSES_URL))
                .andExpect(status().isOk())
                .andExpect(view().name(PublicCourseController.LIST_VIEW))
                .andExpect(model().attribute(PublicCourseController.COURSES_ATTRIBUTE,
                        List.of(ACCOUNTING, DATABASES)))
                .andExpect(content().string(containsString(DATABASES.code())))
                .andExpect(content().string(containsString(DATABASES.name())))
                .andExpect(content().string(containsString(DATABASES.departmentName())))
                .andExpect(content().string(containsString(ACCOUNTING.name())));

    }

    @Test
    void list_shouldShowNoButtonsAndNoLinks_whenUserIsAnonymous() throws Exception {

        when(subjectService.findAllPublicCourses()).thenReturn(List.of(DATABASES));

        mockMvc.perform(get(COURSES_URL))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("data-bs-toggle=\"modal\""))))
                .andExpect(content().string(not(containsString("data-subject-id"))))
                .andExpect(content().string(not(containsString("href=\"/subjects"))))
                .andExpect(content().string(not(containsString("href=\"/groups"))))
                .andExpect(content().string(not(containsString("href=\"/teachers"))));

    }

    @Test
    void list_shouldShowMessage_whenThereAreNoCourses() throws Exception {

        when(subjectService.findAllPublicCourses()).thenReturn(List.of());

        mockMvc.perform(get(COURSES_URL))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(EMPTY_MESSAGE)));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void list_shouldRedirectToSubjects_whenUserIsLoggedIn(String role) throws Exception {

        mockMvc.perform(get(COURSES_URL).with(user(currentUser(USERNAME, role))))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(SUBJECTS_URL));

        verifyNoInteractions(subjectService);

    }

    @Test
    void create_shouldRedirectToLogin_whenUserIsAnonymousSendsPost() throws Exception {

        mockMvc.perform(post(COURSES_URL).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(subjectService);

    }

}
