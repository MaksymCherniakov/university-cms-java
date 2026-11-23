package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.row.university.DepartmentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.SubjectService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

    private static final Long SUBJECT_ID    = 5L;
    private static final Long DEPARTMENT_ID = 10L;

    private static final String SUBJECT_NAME    = "Databases";
    private static final String SUBJECT_CODE    = "DB-101";
    private static final String UPDATED_SUBJECT_NAME = "Databases 2";
    private static final String UPDATED_SUBJECT_CODE = "DB-102";
    private static final String DEPARTMENT_NAME = "Software Engineering";
    private static final String FACULTY_NAME    = "Faculty of IT";

    private static final String USERNAME = "test";
    private static final String STAFF    = "STAFF";
    private static final String STUDENT  = "STUDENT";

    private static final String NAME_PARAM          = "name";
    private static final String CODE_PARAM          = "code";
    private static final String DEPARTMENT_ID_PARAM = "departmentId";

    private static final String LOGIN_URL     = "/login";
    private static final String LIST_URL      = "/subjects";
    private static final String CREATE_URL    = LIST_URL;
    private static final String NEW_FORM_URL  = LIST_URL + "/new";
    private static final String EDIT_FORM_URL = LIST_URL + "/5/edit";
    private static final String UPDATE_URL    = LIST_URL + "/5";
    private static final String CREATE_BUTTON = "href=\"" + NEW_FORM_URL + "\"";

    private static final SubjectRow DATABASES =
            new SubjectRow(1L, SUBJECT_CODE, SUBJECT_NAME, DEPARTMENT_NAME);
    private static final SubjectRow ACCOUNTING =
            new SubjectRow(2L, "ACC-201", "Accounting", "Finance");

    private static final DepartmentRow SOFTWARE_ENGINEERING =
            new DepartmentRow(DEPARTMENT_ID, DEPARTMENT_NAME, FACULTY_NAME);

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

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.LIST_VIEW))
                .andExpect(model().attribute(SubjectController.SUBJECTS_ATTRIBUTE,
                        List.of(ACCOUNTING, DATABASES)));

    }

    @Test
    void list_shouldReturnEmptyList_whenThereAreNoSubjects() throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of());

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(SubjectController.SUBJECTS_ATTRIBUTE, List.of()));

    }

    @Test
    void list_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(LIST_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(subjectService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void list_shouldShowCreateButton_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(CREATE_BUTTON)));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldHideCreateButton_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(CREATE_BUTTON))));

    }

    // Create form (US-39)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void newForm_shouldShowEmptyFormWithDepartments_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(get(NEW_FORM_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.FORM_VIEW))
                .andExpect(model().attributeExists(SubjectController.FORM_ATTRIBUTE))
                .andExpect(model().attribute(SubjectController.DEPARTMENTS_ATTRIBUTE,
                        List.of(SOFTWARE_ENGINEERING)))
                .andExpect(content().string(containsString(FACULTY_NAME + " - " + DEPARTMENT_NAME)));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void newForm_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(NEW_FORM_URL).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(departmentService);

    }

    @Test
    void newForm_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(NEW_FORM_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    // Create (US-39, US-58)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void create_shouldPassFormToServiceAndRedirectToList_whenFormIsValid(String role) throws Exception {

        mockMvc.perform(post(CREATE_URL).with(loggedIn(role)).with(csrf())
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(SubjectController.SUCCESS_ATTRIBUTE, "subjects.created"));

        ArgumentCaptor<SubjectForm> formCaptor = ArgumentCaptor.forClass(SubjectForm.class);
        verify(subjectService).create(formCaptor.capture());

        assertThat(formCaptor.getValue().getName()).isEqualTo(SUBJECT_NAME);
        assertThat(formCaptor.getValue().getCode()).isEqualTo(SUBJECT_CODE);
        assertThat(formCaptor.getValue().getDepartmentId()).isEqualTo(DEPARTMENT_ID);

    }

    @Test
    void create_shouldShowErrorsNearEveryField_whenAllFieldsAreEmpty() throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(post(CREATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, "")
                        .param(CODE_PARAM, "")
                        .param(DEPARTMENT_ID_PARAM, ""))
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

        mockMvc.perform(post(CREATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, "   ")
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE, "name"))
                .andExpect(content().string(containsString(valueOf(SUBJECT_CODE))));

        verify(subjectService, never()).create(any());

    }

    @Test
    void create_shouldShowErrors_whenNameAndCodeAreTooLong() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, "n".repeat(256))
                        .param(CODE_PARAM, "c".repeat(51))
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE, "name", "code"));

        verify(subjectService, never()).create(any());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldReturnForbiddenAndSaveNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(post(CREATE_URL).with(loggedIn(role)).with(csrf())
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void create_shouldReturnForbiddenAndSaveNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(loggedIn(STAFF))
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void create_shouldRedirectToLoginAndSaveNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(csrf())
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(subjectService);

    }

    @Test
    void create_shouldReturnNotFoundAndSaveNothing_whenDepartmentDoesNotExist() throws Exception {

        when(subjectService.create(any(SubjectForm.class))).thenThrow(new EntityNotFoundException("no department"));

        mockMvc.perform(post(CREATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, "999"))
                .andExpect(status().isNotFound());

    }

    // Edit form (US-39)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void editForm_shouldShowFormFilledWithSubject_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        when(subjectService.findFormById(SUBJECT_ID)).thenReturn(filledForm());
        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(get(EDIT_FORM_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.FORM_VIEW))
                .andExpect(model().attribute(SubjectController.SUBJECT_ID_ATTRIBUTE, SUBJECT_ID))
                .andExpect(model().attribute(SubjectController.DEPARTMENTS_ATTRIBUTE,
                        List.of(SOFTWARE_ENGINEERING)))
                .andExpect(content().string(containsString(valueOf(SUBJECT_NAME))))
                .andExpect(content().string(containsString(valueOf(SUBJECT_CODE))))
                .andExpect(content().string(containsString(actionOf(UPDATE_URL))));

    }

    @Test
    void editForm_shouldReturnNotFound_whenSubjectDoesNotExist() throws Exception {

        when(subjectService.findFormById(SUBJECT_ID)).thenThrow(new EntityNotFoundException("no subject"));

        mockMvc.perform(get(EDIT_FORM_URL).with(loggedIn(STAFF)))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void editForm_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(EDIT_FORM_URL).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void editForm_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(EDIT_FORM_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    // Update (US-39, US-58)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void update_shouldPassIdAndFormToServiceAndRedirectToList_whenFormIsValid(String role) throws Exception {

        mockMvc.perform(post(UPDATE_URL).with(loggedIn(role)).with(csrf())
                        .param(NAME_PARAM, UPDATED_SUBJECT_NAME)
                        .param(CODE_PARAM, UPDATED_SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(SubjectController.SUCCESS_ATTRIBUTE, "subjects.updated"));

        ArgumentCaptor<SubjectForm> formCaptor = ArgumentCaptor.forClass(SubjectForm.class);
        verify(subjectService).update(eq(SUBJECT_ID), formCaptor.capture());

        assertThat(formCaptor.getValue().getName()).isEqualTo(UPDATED_SUBJECT_NAME);
        assertThat(formCaptor.getValue().getCode()).isEqualTo(UPDATED_SUBJECT_CODE);
        assertThat(formCaptor.getValue().getDepartmentId()).isEqualTo(DEPARTMENT_ID);

    }

    @Test
    void update_shouldShowErrorsNearEveryFieldAndKeepSubjectId_whenAllFieldsAreEmpty() throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(post(UPDATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, "")
                        .param(CODE_PARAM, "")
                        .param(DEPARTMENT_ID_PARAM, ""))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE,
                        "name", "code", "departmentId"))
                .andExpect(model().attribute(SubjectController.SUBJECT_ID_ATTRIBUTE, SUBJECT_ID))
                .andExpect(content().string(containsString(actionOf(UPDATE_URL))));

        verify(subjectService, never()).update(any(), any());

    }

    @Test
    void update_shouldReturnNotFound_whenSubjectDoesNotExist() throws Exception {

        when(subjectService.update(eq(SUBJECT_ID), any(SubjectForm.class)))
                .thenThrow(new EntityNotFoundException("no subject"));

        mockMvc.perform(post(UPDATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void update_shouldReturnForbiddenAndChangeNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(post(UPDATE_URL).with(loggedIn(role)).with(csrf())
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void update_shouldReturnForbiddenAndChangeNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(UPDATE_URL).with(loggedIn(STAFF))
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void update_shouldRedirectToLoginAndChangeNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(post(UPDATE_URL).with(csrf())
                        .param(NAME_PARAM, SUBJECT_NAME)
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(subjectService);

    }

    // Edit button in the list

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void list_shouldShowEditButtonOfEverySubject_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(content().string(containsString("href=\"/subjects/1/edit\"")))
                .andExpect(content().string(containsString("href=\"/subjects/2/edit\"")));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldHideEditButtonsAndActionsColumn_whenUserIsTeacherOrStudent(String role) throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(content().string(not(containsString("/edit\""))))
                .andExpect(content().string(not(containsString("Actions"))));

    }

    /** The attribute of an input field in the HTML of the form, to check that the field is filled. */
    private static String valueOf(String fieldValue) {
        return "value=\"" + fieldValue + "\"";
    }

    private static String actionOf(String url) {
        return "action=\"" + url + "\"";
    }

    private static RequestPostProcessor loggedIn(String role) {
        return user(USERNAME).roles(role);
    }

    private static SubjectForm filledForm() {

        SubjectForm form = new SubjectForm();
        form.setName(SUBJECT_NAME);
        form.setCode(SUBJECT_CODE);
        form.setDepartmentId(DEPARTMENT_ID);

        return form;

    }

}
