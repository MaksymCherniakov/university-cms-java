package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.service.university.TeacherService;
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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(TeacherController.class)
@Import(SecurityConfig.class)
class TeacherControllerTest {

    private static final String USERNAME = "test";
    private static final String STUDENT  = "STUDENT";

    private static final String LOGIN_URL = "/login";
    private static final String LIST_URL  = "/teachers";

    private static final TeacherRow PETRENKO =
            new TeacherRow(1L, "Ivan", "Petrenko", "ivan.petrenko@example.com", "Software Engineering", true);
    private static final TeacherRow KOVAL =
            new TeacherRow(2L, "Oksana", "Koval", "oksana.koval@example.com", "Finance", false);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeacherService teacherService;

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void list_shouldReturnListViewWithTeachers_whenUserHasAnyRole(String role) throws Exception {

        when(teacherService.findAllRows()).thenReturn(List.of(KOVAL, PETRENKO));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(TeacherController.LIST_VIEW))
                .andExpect(model().attribute(TeacherController.TEACHERS_ATTRIBUTE, List.of(KOVAL, PETRENKO)))
                .andExpect(content().string(containsString(KOVAL.email())))
                .andExpect(content().string(containsString(PETRENKO.email())));

    }

    @Test
    void list_shouldShowEmptyMessage_whenThereAreNoTeachers() throws Exception {

        when(teacherService.findAllRows()).thenReturn(List.of());

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(TeacherController.TEACHERS_ATTRIBUTE, List.of()))
                .andExpect(content().string(containsString("There are no teachers yet.")));

    }

    @Test
    void list_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(LIST_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(teacherService);

    }

    private static RequestPostProcessor loggedIn(String role) {
        return user(USERNAME).roles(role);
    }

}
