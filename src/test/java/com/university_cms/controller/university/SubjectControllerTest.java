package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.row.university.DepartmentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.SubjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(SubjectController.class)
@Import(SecurityConfig.class)
class SubjectControllerTest {

    private static final SubjectRow DATABASES =
            new SubjectRow(1L, "DB-101", "Databases", "Software Engineering");
    private static final SubjectRow ACCOUNTING =
            new SubjectRow(2L, "ACC-201", "Accounting", "Finance");

    private static final DepartmentRow SOFTWARE_ENGINEERING =
            new DepartmentRow(10L, "Software Engineering", "Faculty of IT");

    private static final String CREATE_URL = "/subjects";
    private static final String NEW_FORM_URL = "/subjects/new";
    private static final String CREATE_BUTTON = "href=\"/subjects/new\"";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SubjectService subjectService;

    @MockitoBean
    private DepartmentService departmentService;

    // List (US-57)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void list_shouldReturnListViewWithSubjects_whenUserHasAnyRole(String role) throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get("/subjects").with(user("test").roles(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.LIST_VIEW))
                .andExpect(model().attribute(SubjectController.SUBJECTS_ATTRIBUTE,
                        List.of(ACCOUNTING, DATABASES)));

    }

    @Test
    void list_shouldReturnEmptyList_whenThereAreNoSubjects() throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of());

        mockMvc.perform(get("/subjects").with(user("test").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(model().attribute(SubjectController.SUBJECTS_ATTRIBUTE, List.of()));

    }

    @Test
    void list_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get("/subjects"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(subjectService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void list_shouldShowCreateButton_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        mockMvc.perform(get("/subjects").with(user("test").roles(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(CREATE_BUTTON)));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldHideCreateButton_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get("/subjects").with(user("test").roles(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(CREATE_BUTTON))));

    }

    // Create form (US-39)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void newForm_shouldShowEmptyFormWithDepartments_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(get(NEW_FORM_URL).with(user("test").roles(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.FORM_VIEW))
                .andExpect(model().attributeExists(SubjectController.FORM_ATTRIBUTE))
                .andExpect(model().attribute(SubjectController.DEPARTMENTS_ATTRIBUTE,
                        List.of(SOFTWARE_ENGINEERING)))
                .andExpect(content().string(containsString("Faculty of IT - Software Engineering")));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void newForm_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(NEW_FORM_URL).with(user("test").roles(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(departmentService);

    }

    @Test
    void newForm_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(NEW_FORM_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));

    }

    // Create (US-39, US-58)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void create_shouldPassFormToServiceAndRedirectToList_whenFormIsValid(String role) throws Exception {

        mockMvc.perform(post(CREATE_URL).with(user("test").roles(role)).with(csrf())
                        .param("name", "Databases")
                        .param("code", "DB-101")
                        .param("departmentId", "10"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/subjects"))
                .andExpect(flash().attribute(SubjectController.SUCCESS_ATTRIBUTE, "subjects.created"));

        ArgumentCaptor<SubjectForm> formCaptor = ArgumentCaptor.forClass(SubjectForm.class);
        verify(subjectService).create(formCaptor.capture());

        assertThat(formCaptor.getValue().getName()).isEqualTo("Databases");
        assertThat(formCaptor.getValue().getCode()).isEqualTo("DB-101");
        assertThat(formCaptor.getValue().getDepartmentId()).isEqualTo(10L);

    }

    @Test
    void create_shouldShowErrorsNearEveryField_whenAllFieldsAreEmpty() throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(post(CREATE_URL).with(user("test").roles("STAFF")).with(csrf())
                        .param("name", "")
                        .param("code", "")
                        .param("departmentId", ""))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE,
                        "name", "code", "departmentId"))
                .andExpect(model().attribute(SubjectController.DEPARTMENTS_ATTRIBUTE,
                        List.of(SOFTWARE_ENGINEERING)))
                .andExpect(content().string(containsString("is-invalid")));

        verify(subjectService, never()).create(any());

    }

    @Test
    void create_shouldRejectBlankNameAndKeepTypedValues_whenNameHasOnlySpaces() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(user("test").roles("STAFF")).with(csrf())
                        .param("name", "   ")
                        .param("code", "DB-101")
                        .param("departmentId", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE, "name"))
                .andExpect(content().string(containsString("value=\"DB-101\"")));

        verify(subjectService, never()).create(any());

    }

    @Test
    void create_shouldShowErrors_whenNameAndCodeAreTooLong() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(user("test").roles("STAFF")).with(csrf())
                        .param("name", "n".repeat(256))
                        .param("code", "c".repeat(51))
                        .param("departmentId", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE, "name", "code"));

        verify(subjectService, never()).create(any());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldReturnForbiddenAndSaveNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(post(CREATE_URL).with(user("test").roles(role)).with(csrf())
                        .param("name", "Databases")
                        .param("code", "DB-101")
                        .param("departmentId", "10"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void create_shouldReturnForbiddenAndSaveNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(user("test").roles("STAFF"))
                        .param("name", "Databases")
                        .param("code", "DB-101")
                        .param("departmentId", "10"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void create_shouldRedirectToLoginAndSaveNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(csrf())
                        .param("name", "Databases")
                        .param("code", "DB-101")
                        .param("departmentId", "10"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(subjectService);

    }

}
