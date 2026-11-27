package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.form.university.TeacherForm;
import com.university_cms.dto.row.university.DepartmentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.dto.view.university.TeacherWithSubjects;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.TeacherService;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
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

@WebMvcTest(TeacherController.class)
@Import(SecurityConfig.class)
class TeacherControllerTest {

    private static final String USERNAME = "test";
    private static final String STUDENT  = "STUDENT";
    private static final String STAFF    = "STAFF";

    private static final String LOGIN_URL = "/login";
    private static final String LIST_URL  = "/teachers";

    private static final TeacherRow PETRENKO =
            new TeacherRow(1L, "Ivan", "Petrenko", "ivan.petrenko@example.com", "Software Engineering", true);
    private static final TeacherRow KOVAL =
            new TeacherRow(2L, "Oksana", "Koval", "oksana.koval@example.com", "Finance", false);

    private static final SubjectRow DATABASES =
            new SubjectRow(3L, "DB-101", "Databases", 10L, PETRENKO.departmentName());

    private static final TeacherWithSubjects PETRENKO_WITH_SUBJECTS = new TeacherWithSubjects(PETRENKO.id(),
            PETRENKO.firstName(), PETRENKO.lastName(), PETRENKO.email(), PETRENKO.departmentName(), PETRENKO.active(),
            List.of(DATABASES));
    private static final TeacherWithSubjects KOVAL_WITH_SUBJECTS = new TeacherWithSubjects(KOVAL.id(),
            KOVAL.firstName(), KOVAL.lastName(), KOVAL.email(), KOVAL.departmentName(), KOVAL.active(), List.of());

    private static final DepartmentRow SOFTWARE_ENGINEERING =
            new DepartmentRow(DATABASES.departmentId(), PETRENKO.departmentName(), "Faculty of IT");

    private static final TeacherRow NEW_TEACHER = new TeacherRow(null, "Maria", "Melnyk", "maria.melnyk@example.com",
            SOFTWARE_ENGINEERING.name(), true);

    private static final String WRONG_EMAIL = "not-an-email";

    private static final String FIRST_NAME_FIELD    = "firstName";
    private static final String LAST_NAME_FIELD     = "lastName";
    private static final String EMAIL_FIELD         = "email";
    private static final String DEPARTMENT_ID_FIELD = "departmentId";

    private static final String MODAL         = "id=\"teacherModal\"";
    private static final String CREATE_BUTTON = "data-bs-target=\"#teacherModal\"";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeacherService teacherService;

    @MockitoBean
    private DepartmentService departmentService;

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

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void list_shouldShowCreateButtonAndEmptyWindowWithDepartments_whenUserIsStaffAdminOrOwner(String role)
            throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(SOFTWARE_ENGINEERING));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists(TeacherController.FORM_ATTRIBUTE))
                .andExpect(model().attributeDoesNotExist(TeacherController.OPEN_MODAL_ATTRIBUTE))
                .andExpect(model().attribute(TeacherController.DEPARTMENTS_ATTRIBUTE, List.of(SOFTWARE_ENGINEERING)))
                .andExpect(content().string(containsString(CREATE_BUTTON)))
                .andExpect(content().string(containsString(MODAL)))
                .andExpect(content().string(containsString(
                        SOFTWARE_ENGINEERING.facultyName() + " - " + SOFTWARE_ENGINEERING.name())));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldHideCreateButtonWindowAndScript_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(CREATE_BUTTON))))
                .andExpect(content().string(not(containsString(MODAL))))
                .andExpect(content().string(not(containsString("teacher-modal.js"))));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void create_shouldCreateTeacherWithTypedDataAndRedirectToList_whenFormIsValid(String role) throws Exception {

        ArgumentCaptor<TeacherForm> savedForm = ArgumentCaptor.forClass(TeacherForm.class);

        mockMvc.perform(newTeacherRequest().with(loggedIn(role)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(TeacherController.SUCCESS_ATTRIBUTE, TeacherMessage.CREATED.getKey()));

        verify(teacherService).create(savedForm.capture());
        assertThat(savedForm.getValue().getFirstName()).isEqualTo(NEW_TEACHER.firstName());
        assertThat(savedForm.getValue().getLastName()).isEqualTo(NEW_TEACHER.lastName());
        assertThat(savedForm.getValue().getEmail()).isEqualTo(NEW_TEACHER.email());
        assertThat(savedForm.getValue().getDepartmentId()).isEqualTo(SOFTWARE_ENGINEERING.id());

    }

    @Test
    void create_shouldShowListWithOpenWindowErrorsAndTypedValues_whenFieldsAreEmptyOrWrong() throws Exception {

        mockMvc.perform(post(LIST_URL).with(csrf()).with(loggedIn(STAFF))
                        .param(FIRST_NAME_FIELD, "")
                        .param(LAST_NAME_FIELD, NEW_TEACHER.lastName())
                        .param(EMAIL_FIELD, WRONG_EMAIL)
                        .param(DEPARTMENT_ID_FIELD, ""))
                .andExpect(status().isOk())
                .andExpect(view().name(TeacherController.LIST_VIEW))
                .andExpect(model().attribute(TeacherController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attributeHasFieldErrors(TeacherController.FORM_ATTRIBUTE, FIRST_NAME_FIELD,
                        EMAIL_FIELD, DEPARTMENT_ID_FIELD))
                .andExpect(content().string(containsString("value=\"" + NEW_TEACHER.lastName() + "\"")))
                .andExpect(content().string(containsString("value=\"" + WRONG_EMAIL + "\"")))
                .andExpect(content().string(containsString("Choose a department.")))
                .andExpect(content().string(containsString("data-open=\"true\"")));

        verify(teacherService, never()).create(any());

    }

    @Test
    void create_shouldShowErrorNearEmailAndKeepWindowOpen_whenEmailIsTaken() throws Exception {

        doThrow(new EmailTakenException(NEW_TEACHER.email(), null)).when(teacherService).create(any());

        mockMvc.perform(newTeacherRequest().with(loggedIn(STAFF)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(TeacherController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attributeHasFieldErrorCode(TeacherController.FORM_ATTRIBUTE, EMAIL_FIELD,
                        TeacherController.EMAIL_TAKEN_ERROR_CODE))
                .andExpect(content().string(containsString("A user with this email already exists.")));

    }

    @Test
    void create_shouldReturnNotFound_whenDepartmentDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("Department %d not found".formatted(SOFTWARE_ENGINEERING.id())))
                .when(teacherService).create(any());

        mockMvc.perform(newTeacherRequest().with(loggedIn(STAFF)))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldReturnForbiddenAndCreateNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(newTeacherRequest().with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(teacherService);

    }

    @Test
    void create_shouldRedirectToLoginAndCreateNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(newTeacherRequest())
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(teacherService);

    }

    private static MockHttpServletRequestBuilder newTeacherRequest() {
        return post(LIST_URL).with(csrf())
                .param(FIRST_NAME_FIELD, NEW_TEACHER.firstName())
                .param(LAST_NAME_FIELD, NEW_TEACHER.lastName())
                .param(EMAIL_FIELD, NEW_TEACHER.email())
                .param(DEPARTMENT_ID_FIELD, SOFTWARE_ENGINEERING.id().toString());
    }

    private static String detailsUrl(Long id) {
        return LIST_URL + "/" + id;
    }

    private static RequestPostProcessor loggedIn(String role) {
        return user(USERNAME).roles(role);
    }

}
