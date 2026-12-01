package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.row.university.DepartmentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.exception.university.SubjectInUseException;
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

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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

    private static final String SUBJECT_NAME         = "Databases";
    private static final String SUBJECT_CODE         = "DB-101";
    private static final String UPDATED_SUBJECT_NAME = "Databases 2";
    private static final String UPDATED_SUBJECT_CODE = "DB-102";
    private static final String DEPARTMENT_NAME      = "Software Engineering";
    private static final String FACULTY_NAME         = "Faculty of IT";

    private static final String USERNAME = "test";
    private static final String STAFF    = "STAFF";
    private static final String STUDENT  = "STUDENT";
    private static final String ADMIN    = "ADMIN";

    private static final String NAME_PARAM          = "name";
    private static final String CODE_PARAM          = "code";
    private static final String DEPARTMENT_ID_PARAM = "departmentId";

    private static final String LOGIN_URL  = "/login";
    private static final String LIST_URL   = "/subjects";
    private static final String CREATE_URL = LIST_URL;
    private static final String UPDATE_URL = LIST_URL + "/5";
    private static final String DELETE_URL = LIST_URL + "/5/delete";

    /** The modal window with the form, which only the roles that may change subjects have in the page. */
    private static final String MODAL = "id=\"subjectModal\"";
    private static final String EDIT_BUTTON = "data-subject-id=";
    private static final String DELETE_BUTTON = "data-delete-subject-id=";
    private static final String DELETE_MODAL = "id=\"subjectDeleteModal\"";

    private static final SubjectRow DATABASES =
            new SubjectRow(1L, SUBJECT_CODE, SUBJECT_NAME, DEPARTMENT_ID, DEPARTMENT_NAME);
    private static final SubjectRow ACCOUNTING =
            new SubjectRow(2L, "ACC-201", "Accounting", 20L, "Finance");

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
    void list_shouldShowEmptyFormWithDepartmentsInModal_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists(SubjectController.FORM_ATTRIBUTE))
                .andExpect(model().attributeDoesNotExist(SubjectController.OPEN_MODAL_ATTRIBUTE))
                .andExpect(model().attribute(SubjectController.DEPARTMENTS_ATTRIBUTE,
                        List.of(SOFTWARE_ENGINEERING)))
                .andExpect(content().string(containsString(MODAL)))
                .andExpect(content().string(containsString(actionOf(CREATE_URL))))
                .andExpect(content().string(containsString(FACULTY_NAME + " - " + DEPARTMENT_NAME)));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldHideModalAndScript_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(MODAL))))
                .andExpect(content().string(not(containsString("subject-modal.js"))))
                .andExpect(content().string(not(containsString("data-bs-target=\"#subjectModal\""))));

    }

    // Edit button in the list: only an icon with a tooltip

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void list_shouldShowIconButtonWithTooltipAndDataOfEverySubject_whenUserIsStaffAdminOrOwner(String role)
            throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(content().string(containsString(EDIT_BUTTON + "\"1\"")))
                .andExpect(content().string(containsString(EDIT_BUTTON + "\"2\"")))
                .andExpect(content().string(containsString("data-subject-name=\"" + SUBJECT_NAME + "\"")))
                .andExpect(content().string(containsString("data-subject-code=\"" + SUBJECT_CODE + "\"")))
                .andExpect(content().string(containsString("data-subject-department-id=\"" + DEPARTMENT_ID + "\"")))
                .andExpect(content().string(containsString("title=\"Edit\"")))
                .andExpect(content().string(containsString("aria-label=\"Edit\"")))
                .andExpect(content().string(containsString("<svg")));

    }

    @Test
    void list_shouldShowNoTextInsideEditButton_whenUserIsStaff() throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(DATABASES));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STAFF)))
                .andExpect(content().string(not(containsString(">Edit<"))));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldHideEditButtonsAndActionsColumn_whenUserIsTeacherOrStudent(String role) throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(content().string(not(containsString(EDIT_BUTTON))))
                .andExpect(content().string(not(containsString("Actions"))));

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
    void create_shouldShowListWithOpenModalAndErrorsNearEveryField_whenAllFieldsAreEmpty() throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(DATABASES));
        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(post(CREATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, "")
                        .param(CODE_PARAM, "")
                        .param(DEPARTMENT_ID_PARAM, ""))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.LIST_VIEW))
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE,
                        NAME_PARAM, CODE_PARAM, DEPARTMENT_ID_PARAM))
                .andExpect(model().attribute(SubjectController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attributeDoesNotExist(SubjectController.SUBJECT_ID_ATTRIBUTE))
                .andExpect(model().attribute(SubjectController.SUBJECTS_ATTRIBUTE, List.of(DATABASES)))
                .andExpect(model().attribute(SubjectController.DEPARTMENTS_ATTRIBUTE,
                        List.of(SOFTWARE_ENGINEERING)))
                .andExpect(content().string(containsString("data-open=\"true\"")))
                .andExpect(content().string(containsString("is-invalid")))
                .andExpect(content().string(containsString(actionOf(CREATE_URL))));

        verify(subjectService, never()).create(any());

    }

    @Test
    void create_shouldRejectBlankNameAndKeepTypedValues_whenNameHasOnlySpaces() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, "   ")
                        .param(CODE_PARAM, SUBJECT_CODE)
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.LIST_VIEW))
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE, NAME_PARAM))
                .andExpect(content().string(containsString("value=\"" + SUBJECT_CODE + "\"")));

        verify(subjectService, never()).create(any());

    }

    @Test
    void create_shouldShowErrors_whenNameAndCodeAreTooLong() throws Exception {

        mockMvc.perform(post(CREATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, "n".repeat(256))
                        .param(CODE_PARAM, "c".repeat(51))
                        .param(DEPARTMENT_ID_PARAM, DEPARTMENT_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE,
                        NAME_PARAM, CODE_PARAM));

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
    void update_shouldShowListWithOpenEditModalAndErrors_whenAllFieldsAreEmpty() throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(post(UPDATE_URL).with(loggedIn(STAFF)).with(csrf())
                        .param(NAME_PARAM, "")
                        .param(CODE_PARAM, "")
                        .param(DEPARTMENT_ID_PARAM, ""))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.LIST_VIEW))
                .andExpect(model().attributeHasFieldErrors(SubjectController.FORM_ATTRIBUTE,
                        NAME_PARAM, CODE_PARAM, DEPARTMENT_ID_PARAM))
                .andExpect(model().attribute(SubjectController.OPEN_MODAL_ATTRIBUTE, true))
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

    // Delete (US-52, US-53)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN"})
    void delete_shouldDeleteSubjectAndRedirectToList_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post(DELETE_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(SubjectController.SUCCESS_ATTRIBUTE, "subjects.deleted"));

        verify(subjectService).deleteById(SUBJECT_ID);

    }

    @Test
    void delete_shouldStayOnListWithMessage_whenLessonsUseSubject() throws Exception {

        doThrow(new SubjectInUseException(SUBJECT_ID)).when(subjectService).deleteById(SUBJECT_ID);

        mockMvc.perform(post(DELETE_URL).with(loggedIn(ADMIN)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(SubjectController.ERROR_ATTRIBUTE, "subjects.delete.inUse"))
                .andExpect(flash().attributeCount(1));

    }

    @Test
    void delete_shouldReturnNotFound_whenSubjectDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("no subject")).when(subjectService).deleteById(SUBJECT_ID);

        mockMvc.perform(post(DELETE_URL).with(loggedIn(ADMIN)).with(csrf()))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void delete_shouldReturnForbiddenAndDeleteNothing_whenUserIsNotAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post(DELETE_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void delete_shouldReturnForbiddenAndDeleteNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(DELETE_URL).with(loggedIn(ADMIN)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(subjectService);

    }

    @Test
    void delete_shouldRedirectToLoginAndDeleteNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(post(DELETE_URL).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(subjectService);

    }

    @Test
    void delete_shouldNotDeleteWithGetRequest_whenUserIsAdmin() throws Exception {

        mockMvc.perform(get(DELETE_URL).with(loggedIn(ADMIN)))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(subjectService);

    }

    // Delete button and confirmation window in the list

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN"})
    void list_shouldShowDeleteIconButtonWithTooltipAndConfirmationWindow_whenUserIsAdminOrOwner(String role)
            throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(content().string(containsString(DELETE_BUTTON + "\"1\"")))
                .andExpect(content().string(containsString(DELETE_BUTTON + "\"2\"")))
                .andExpect(content().string(containsString("data-delete-subject-name=\"" + SUBJECT_NAME + "\"")))
                .andExpect(content().string(containsString("title=\"Delete\"")))
                .andExpect(content().string(containsString(DELETE_MODAL)));

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void list_shouldHideDeleteButtonAndConfirmationWindow_whenUserIsNotAdminOrOwner(String role) throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(DELETE_BUTTON))))
                .andExpect(content().string(not(containsString(DELETE_MODAL))));

    }

    @Test
    void list_shouldShowEditButtonButNoDeleteButton_whenUserIsStaff() throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(DATABASES));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STAFF)))
                .andExpect(content().string(containsString(EDIT_BUTTON)))
                .andExpect(content().string(not(containsString(DELETE_BUTTON))));

    }

    private static String actionOf(String url) {
        return "action=\"" + url + "\"";
    }

    private static RequestPostProcessor loggedIn(String role) {
        return user(currentUser(USERNAME, role));
    }

}
