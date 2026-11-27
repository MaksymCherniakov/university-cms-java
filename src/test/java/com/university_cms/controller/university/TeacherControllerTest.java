package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.dto.view.university.TeacherWithSubjects;
import com.university_cms.service.university.TeacherService;
import jakarta.persistence.EntityNotFoundException;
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
import static org.hamcrest.Matchers.not;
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

    private static final SubjectRow DATABASES =
            new SubjectRow(3L, "DB-101", "Databases", 10L, PETRENKO.departmentName());

    private static final TeacherWithSubjects PETRENKO_WITH_SUBJECTS = new TeacherWithSubjects(PETRENKO.id(), PETRENKO.firstName(),
            PETRENKO.lastName(), PETRENKO.email(), PETRENKO.departmentName(), PETRENKO.active(), List.of(DATABASES));
    private static final TeacherWithSubjects KOVAL_WITH_SUBJECTS = new TeacherWithSubjects(KOVAL.id(), KOVAL.firstName(),
            KOVAL.lastName(), KOVAL.email(), KOVAL.departmentName(), KOVAL.active(), List.of());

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

    @Test
    void list_shouldLinkEveryTeacherToTheirPage_whenTeachersExist() throws Exception {

        when(teacherService.findAllRows()).thenReturn(List.of(KOVAL, PETRENKO));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString("href=\"" + detailsUrl(KOVAL.id()) + "\"")))
                .andExpect(content().string(containsString("href=\"" + detailsUrl(PETRENKO.id()) + "\"")));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void details_shouldReturnDetailsViewWithTeacher_whenUserHasAnyRole(String role) throws Exception {

        when(teacherService.findWithSubjects(PETRENKO.id())).thenReturn(PETRENKO_WITH_SUBJECTS);

        mockMvc.perform(get(detailsUrl(PETRENKO.id())).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(TeacherController.DETAILS_VIEW))
                .andExpect(model().attribute(TeacherController.TEACHER_ATTRIBUTE, PETRENKO_WITH_SUBJECTS));

    }

    @Test
    void details_shouldShowTeacherDataAndCourses_whenTeacherHasLessons() throws Exception {

        when(teacherService.findWithSubjects(PETRENKO.id())).thenReturn(PETRENKO_WITH_SUBJECTS);

        mockMvc.perform(get(detailsUrl(PETRENKO.id())).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString(PETRENKO.lastName() + " " + PETRENKO.firstName())))
                .andExpect(content().string(containsString(PETRENKO.email())))
                .andExpect(content().string(containsString(PETRENKO.departmentName())))
                .andExpect(content().string(containsString("Active")))
                .andExpect(content().string(containsString(DATABASES.code())))
                .andExpect(content().string(containsString(DATABASES.name())))
                .andExpect(content().string(not(containsString("No courses yet."))));

    }

    @Test
    void details_shouldShowEmptyMessageAndInactiveStatus_whenTeacherHasNoLessonsAndIsDeactivated() throws Exception {

        when(teacherService.findWithSubjects(KOVAL.id())).thenReturn(KOVAL_WITH_SUBJECTS);

        mockMvc.perform(get(detailsUrl(KOVAL.id())).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inactive")))
                .andExpect(content().string(containsString("No courses yet.")));

    }

    @Test
    void details_shouldReturnNotFound_whenTeacherDoesNotExist() throws Exception {

        when(teacherService.findWithSubjects(PETRENKO.id()))
                .thenThrow(new EntityNotFoundException("Teacher %d not found".formatted(PETRENKO.id())));

        mockMvc.perform(get(detailsUrl(PETRENKO.id())).with(loggedIn(STUDENT)))
                .andExpect(status().isNotFound());

    }

    @Test
    void details_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(detailsUrl(PETRENKO.id())))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(teacherService);

    }

    private static String detailsUrl(Long id) {
        return LIST_URL + "/" + id;
    }

    private static RequestPostProcessor loggedIn(String role) {
        return user(USERNAME).roles(role);
    }

}
