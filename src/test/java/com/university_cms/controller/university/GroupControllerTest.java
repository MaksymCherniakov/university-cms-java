package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.controller.enums.message.GroupMessage;
import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.row.university.FacultyRow;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.view.university.GroupDetails;
import com.university_cms.exception.university.GroupHasLessonsException;
import com.university_cms.exception.university.GroupHasStudentsException;
import com.university_cms.exception.university.GroupNameTakenException;
import com.university_cms.exception.university.StudentInactiveException;
import com.university_cms.service.university.FacultyService;
import com.university_cms.service.university.GroupService;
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

@WebMvcTest(GroupController.class)
@Import(SecurityConfig.class)
class GroupControllerTest {

    private static final String USERNAME = "test";
    private static final String STAFF    = "STAFF";
    private static final String ADMIN    = "ADMIN";
    private static final String STUDENT  = "STUDENT";

    private static final String NAME_PARAM       = "name";
    private static final String FACULTY_ID_PARAM = "facultyId";
    private static final String STUDENT_ID_PARAM = "studentId";
    private static final String STUDENTS_PATH    = "/students";

    private static final String LOGIN_URL = "/login";
    private static final String LIST_URL  = "/groups";

    private static final String MODAL        = "id=\"groupModal\"";
    private static final String MODAL_SCRIPT = "group-modal.js";

    private static final String DELETE_BUTTON = "data-delete-group-id=";
    private static final String DELETE_MODAL  = "id=\"groupDeleteModal\"";

    private static final GroupRow FIT_107 =
            new GroupRow(1L, 10L, "FIT", "107", "Faculty of Information Technology", 25L);
    private static final GroupRow ECO_201 =
            new GroupRow(2L, 20L, "ECO", "201", "Faculty of Economics", 0L);

    private static final StudentRow INACTIVE_STUDENT = new StudentRow(10L, "Andrii", "Bondar",
            "andrii.bondar@test.example", FIT_107.id(), FIT_107.facultyShortName(), FIT_107.name(), false);
    private static final StudentRow ACTIVE_STUDENT = new StudentRow(11L, "Olena", "Shevchenko",
            "olena.shevchenko@test.example", FIT_107.id(), FIT_107.facultyShortName(), FIT_107.name(), true);

    private static final SubjectRow DATABASES =
            new SubjectRow(20L, "DB-101", "Databases", 30L, "Software Engineering");

    private static final GroupDetails FIT_107_DETAILS =
            details(FIT_107, List.of(INACTIVE_STUDENT, ACTIVE_STUDENT), List.of(DATABASES));
    private static final GroupDetails ECO_201_DETAILS =
            details(ECO_201, List.of(), List.of());

    private static final FacultyRow FIT_FACULTY =
            new FacultyRow(FIT_107.facultyId(), FIT_107.facultyName(), FIT_107.facultyShortName());

    private static final StudentRow STUDENT_OF_OTHER_GROUP = new StudentRow(12L, "Petro", "Kovalenko",
            "petro.kovalenko@test.example", ECO_201.id(), ECO_201.facultyShortName(), ECO_201.name(), true);
    private static final StudentRow STUDENT_WITHOUT_GROUP = new StudentRow(13L, "Maria", "Melnyk",
            "maria.melnyk@test.example", null, null, null, true);

    private final GroupForm newGroup = groupForm("208", FIT_FACULTY.id());

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    @MockitoBean
    private FacultyService facultyService;

    // List

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void list_shouldReturnListViewWithGroups_whenUserHasAnyRole(String role) throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(ECO_201, FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attribute(GroupController.GROUPS_ATTRIBUTE, List.of(ECO_201, FIT_107)));

    }

    @Test
    void list_shouldShowGroupsWithFacultyShortName_whenGroupsExist() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(ECO_201, FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString(displayName(ECO_201))))
                .andExpect(content().string(containsString(displayName(FIT_107))))
                .andExpect(content().string(containsString(FIT_107.facultyName())));

    }

    @Test
    void list_shouldShowEmptyMessage_whenThereAreNoGroups() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of());

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(GroupController.GROUPS_ATTRIBUTE, List.of()))
                .andExpect(content().string(containsString("There are no groups yet.")));

    }

    @Test
    void list_shouldLinkEveryGroupToItsPage_whenGroupsExist() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString("href=\"" + detailsUrl(FIT_107) + "\"")));

    }

    @Test
    void list_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(LIST_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void list_shouldShowCreateButtonAndWindowWithFaculties_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        when(facultyService.findAllRows()).thenReturn(List.of(FIT_FACULTY));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(model().attribute(GroupController.FACULTIES_ATTRIBUTE, List.of(FIT_FACULTY)))
                .andExpect(content().string(containsString(MODAL)))
                .andExpect(content().string(containsString(MODAL_SCRIPT)))
                .andExpect(content().string(containsString(FIT_FACULTY.name() + " (" + FIT_FACULTY.shortName() + ")")));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldHideCreateButtonAndWindow_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(MODAL))))
                .andExpect(content().string(not(containsString(MODAL_SCRIPT))))
                .andExpect(content().string(not(containsString("data-bs-target=\"#groupModal\""))));

    }

    // Create

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void create_shouldPassFormToServiceAndRedirectToList_whenFormIsValid(String role) throws Exception {

        mockMvc.perform(createRequest(newGroup).with(loggedIn(role)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(GroupController.SUCCESS_ATTRIBUTE, GroupMessage.CREATED.getKey()));

        ArgumentCaptor<GroupForm> formCaptor = ArgumentCaptor.forClass(GroupForm.class);
        verify(groupService).create(formCaptor.capture());

        assertThat(formCaptor.getValue().getName()).isEqualTo(newGroup.getName());
        assertThat(formCaptor.getValue().getFacultyId()).isEqualTo(newGroup.getFacultyId());

    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc", "10", "1234", "007", "707", "1a2"})
    void create_shouldShowListWithOpenWindowAndErrorNearName_whenNameIsNotThreeDigitsFrom1To6(String name)
            throws Exception {

        newGroup.setName(name);

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));
        when(facultyService.findAllRows()).thenReturn(List.of(FIT_FACULTY));

        mockMvc.perform(createRequest(newGroup).with(loggedIn(STAFF)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attributeHasFieldErrors(GroupController.FORM_ATTRIBUTE, NAME_PARAM))
                .andExpect(model().attributeErrorCount(GroupController.FORM_ATTRIBUTE, 1))
                .andExpect(model().attribute(GroupController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attribute(GroupController.GROUPS_ATTRIBUTE, List.of(FIT_107)))
                .andExpect(model().attribute(GroupController.FACULTIES_ATTRIBUTE, List.of(FIT_FACULTY)))
                .andExpect(content().string(containsString("data-open=\"true\"")))
                .andExpect(content().string(containsString("is-invalid")))
                .andExpect(content().string(containsString("The name must be three digits")))
                .andExpect(content().string(containsString("value=\"" + name + "\"")));

        verify(groupService, never()).create(any());

    }

    @Test
    void create_shouldShowErrorNearFacultyAndKeepName_whenFacultyIsNotChosen() throws Exception {

        mockMvc.perform(post(LIST_URL).with(csrf()).with(loggedIn(STAFF))
                        .param(NAME_PARAM, newGroup.getName())
                        .param(FACULTY_ID_PARAM, ""))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attributeHasFieldErrors(GroupController.FORM_ATTRIBUTE, FACULTY_ID_PARAM))
                .andExpect(model().attribute(GroupController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(content().string(containsString("value=\"" + newGroup.getName() + "\"")));

        verify(groupService, never()).create(any());

    }

    /** The name is unique only inside a faculty, so the service (not the form) knows that the name is taken. */
    @Test
    void create_shouldShowErrorNearNameAndKeepValues_whenFacultyAlreadyHasGroupWithThisName() throws Exception {

        when(groupService.create(any(GroupForm.class)))
                .thenThrow(new GroupNameTakenException(FIT_FACULTY.id(), newGroup.getName()));
        when(facultyService.findAllRows()).thenReturn(List.of(FIT_FACULTY));

        mockMvc.perform(createRequest(newGroup).with(loggedIn(STAFF)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attributeHasFieldErrorCode(GroupController.FORM_ATTRIBUTE, NAME_PARAM,
                        GroupController.NAME_TAKEN_ERROR_CODE))
                .andExpect(model().attribute(GroupController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(content().string(containsString("This faculty already has a group with this name.")))
                .andExpect(content().string(containsString("value=\"" + newGroup.getName() + "\"")));

    }

    @Test
    void create_shouldReturnNotFound_whenFacultyDoesNotExist() throws Exception {

        when(groupService.create(any(GroupForm.class)))
                .thenThrow(new EntityNotFoundException("Faculty %d not found".formatted(FIT_FACULTY.id())));

        mockMvc.perform(createRequest(newGroup).with(loggedIn(STAFF)))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void create_shouldReturnForbiddenAndSaveNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(createRequest(newGroup).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void create_shouldReturnForbiddenAndSaveNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(LIST_URL).with(loggedIn(STAFF))
                        .param(NAME_PARAM, newGroup.getName())
                        .param(FACULTY_ID_PARAM, newGroup.getFacultyId().toString()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void create_shouldRedirectToLoginAndSaveNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(createRequest(newGroup))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    // Edit

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void list_shouldShowEditButtonWithDataOfGroup_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(content().string(containsString("Actions")))
                .andExpect(content().string(containsString("data-group-id=\"" + FIT_107.id() + "\"")))
                .andExpect(content().string(containsString("data-group-name=\"" + FIT_107.name() + "\"")))
                .andExpect(content().string(containsString("data-group-faculty-id=\"" + FIT_107.facultyId() + "\"")));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldHideEditButtonsAndActionsColumn_whenUserIsTeacherOrStudent(String role) throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(content().string(not(containsString("data-group-id="))))
                .andExpect(content().string(not(containsString("Actions"))));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void update_shouldPassIdAndFormToServiceAndRedirectToList_whenFormIsValid(String role) throws Exception {

        mockMvc.perform(updateRequest(FIT_107, newGroup).with(loggedIn(role)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(GroupController.SUCCESS_ATTRIBUTE, GroupMessage.UPDATED.getKey()));

        ArgumentCaptor<GroupForm> formCaptor = ArgumentCaptor.forClass(GroupForm.class);
        verify(groupService).update(eq(FIT_107.id()), formCaptor.capture());

        assertThat(formCaptor.getValue().getName()).isEqualTo(newGroup.getName());
        assertThat(formCaptor.getValue().getFacultyId()).isEqualTo(newGroup.getFacultyId());

    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc", "10", "1234", "007", "707", "1a2"})
    void update_shouldShowListWithOpenEditWindowAndErrorNearName_whenNameIsNotThreeDigitsFrom1To6(String name)
            throws Exception {

        newGroup.setName(name);

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));
        when(facultyService.findAllRows()).thenReturn(List.of(FIT_FACULTY));

        mockMvc.perform(updateRequest(FIT_107, newGroup).with(loggedIn(STAFF)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attributeHasFieldErrors(GroupController.FORM_ATTRIBUTE, NAME_PARAM))
                .andExpect(model().attributeErrorCount(GroupController.FORM_ATTRIBUTE, 1))
                .andExpect(model().attribute(GroupController.GROUP_ID_ATTRIBUTE, FIT_107.id()))
                .andExpect(model().attribute(GroupController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(content().string(containsString("data-open=\"true\"")))
                .andExpect(content().string(containsString("action=\"" + detailsUrl(FIT_107) + "\"")))
                .andExpect(content().string(containsString("Edit group")))
                .andExpect(content().string(containsString("value=\"" + name + "\"")));

        verify(groupService, never()).update(any(), any());

    }

    @Test
    void update_shouldShowErrorNearFacultyAndKeepName_whenFacultyIsNotChosen() throws Exception {

        mockMvc.perform(post(detailsUrl(FIT_107)).with(csrf()).with(loggedIn(STAFF))
                        .param(NAME_PARAM, newGroup.getName())
                        .param(FACULTY_ID_PARAM, ""))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(GroupController.FORM_ATTRIBUTE, FACULTY_ID_PARAM))
                .andExpect(model().attribute(GroupController.GROUP_ID_ATTRIBUTE, FIT_107.id()))
                .andExpect(content().string(containsString("value=\"" + newGroup.getName() + "\"")));

        verify(groupService, never()).update(any(), any());

    }

    @Test
    void update_shouldShowErrorNearNameAndKeepValues_whenAnotherGroupOfFacultyHasThisName() throws Exception {

        when(groupService.update(eq(FIT_107.id()), any(GroupForm.class)))
                .thenThrow(new GroupNameTakenException(FIT_FACULTY.id(), newGroup.getName()));
        when(facultyService.findAllRows()).thenReturn(List.of(FIT_FACULTY));

        mockMvc.perform(updateRequest(FIT_107, newGroup).with(loggedIn(STAFF)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attributeHasFieldErrorCode(GroupController.FORM_ATTRIBUTE, NAME_PARAM,
                        GroupController.NAME_TAKEN_ERROR_CODE))
                .andExpect(model().attribute(GroupController.GROUP_ID_ATTRIBUTE, FIT_107.id()))
                .andExpect(content().string(containsString("This faculty already has a group with this name.")))
                .andExpect(content().string(containsString("value=\"" + newGroup.getName() + "\"")));

    }

    @Test
    void update_shouldReturnNotFound_whenGroupDoesNotExist() throws Exception {

        when(groupService.update(eq(FIT_107.id()), any(GroupForm.class)))
                .thenThrow(new EntityNotFoundException("Group %d not found".formatted(FIT_107.id())));

        mockMvc.perform(updateRequest(FIT_107, newGroup).with(loggedIn(STAFF)))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void update_shouldReturnForbiddenAndChangeNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(updateRequest(FIT_107, newGroup).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void update_shouldReturnForbiddenAndChangeNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(detailsUrl(FIT_107)).with(loggedIn(STAFF))
                        .param(NAME_PARAM, newGroup.getName())
                        .param(FACULTY_ID_PARAM, newGroup.getFacultyId().toString()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void update_shouldRedirectToLoginAndChangeNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(updateRequest(FIT_107, newGroup))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN"})
    void delete_shouldDeleteGroupAndRedirectToList_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post(deleteUrl(FIT_107)).with(csrf()).with(loggedIn(role)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(GroupController.SUCCESS_ATTRIBUTE, GroupMessage.DELETED.getKey()));

        verify(groupService).deleteById(FIT_107.id());

    }

    @Test
    void delete_shouldStayOnListWithMessage_whenGroupHasStudents() throws Exception {

        doThrow(new GroupHasStudentsException(FIT_107.id())).when(groupService).deleteById(FIT_107.id());

        mockMvc.perform(post(deleteUrl(FIT_107)).with(csrf()).with(loggedIn(ADMIN)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(GroupController.ERROR_ATTRIBUTE, GroupMessage.HAS_STUDENTS.getKey()))
                .andExpect(flash().attributeCount(1));

    }

    @Test
    void delete_shouldStayOnListWithMessage_whenGroupHasLessons() throws Exception {

        doThrow(new GroupHasLessonsException(FIT_107.id())).when(groupService).deleteById(FIT_107.id());

        mockMvc.perform(post(deleteUrl(FIT_107)).with(csrf()).with(loggedIn(ADMIN)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST_URL))
                .andExpect(flash().attribute(GroupController.ERROR_ATTRIBUTE, GroupMessage.HAS_LESSONS.getKey()))
                .andExpect(flash().attributeCount(1));

    }

    @Test
    void list_shouldShowReasonOfNotDeleting_whenFlashHasErrorMessage() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(ADMIN))
                        .flashAttr(GroupController.ERROR_ATTRIBUTE, GroupMessage.HAS_STUDENTS.getKey()))
                .andExpect(content().string(containsString("it still has students")));

        mockMvc.perform(get(LIST_URL).with(loggedIn(ADMIN))
                        .flashAttr(GroupController.ERROR_ATTRIBUTE, GroupMessage.HAS_LESSONS.getKey()))
                .andExpect(content().string(containsString("it has lessons")));

    }

    @Test
    void delete_shouldReturnNotFound_whenGroupDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("Group %d not found".formatted(FIT_107.id())))
                .when(groupService).deleteById(FIT_107.id());

        mockMvc.perform(post(deleteUrl(FIT_107)).with(csrf()).with(loggedIn(ADMIN)))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void delete_shouldReturnForbiddenAndDeleteNothing_whenUserIsNotAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post(deleteUrl(FIT_107)).with(csrf()).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void delete_shouldReturnForbiddenAndDeleteNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(deleteUrl(FIT_107)).with(loggedIn(ADMIN)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void delete_shouldRedirectToLoginAndDeleteNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(post(deleteUrl(FIT_107)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    @Test
    void delete_shouldNotDeleteWithGetRequest_whenUserIsAdmin() throws Exception {

        mockMvc.perform(get(deleteUrl(FIT_107)).with(loggedIn(ADMIN)))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN"})
    void list_shouldShowDeleteIconButtonWithTooltipAndConfirmationWindow_whenUserIsAdminOrOwner(String role)
            throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(ECO_201, FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(content().string(containsString(DELETE_BUTTON + "\"" + FIT_107.id() + "\"")))
                .andExpect(content().string(containsString(DELETE_BUTTON + "\"" + ECO_201.id() + "\"")))
                .andExpect(content().string(containsString("data-delete-group-name=\"" + displayName(FIT_107) + "\"")))
                .andExpect(content().string(containsString("title=\"Delete\"")))
                .andExpect(content().string(containsString(DELETE_MODAL)));

    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void list_shouldHideDeleteButtonAndConfirmationWindow_whenUserIsNotAdminOrOwner(String role) throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(DELETE_BUTTON))))
                .andExpect(content().string(not(containsString(DELETE_MODAL))));

    }

    @Test
    void list_shouldShowEditButtonButNoDeleteButton_whenUserIsStaff() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STAFF)))
                .andExpect(content().string(containsString("data-group-id=")))
                .andExpect(content().string(not(containsString(DELETE_BUTTON))));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void details_shouldShowAddFormWithCandidatesAndRemoveButtons_whenUserIsStaffAdminOrOwner(String role)
            throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);
        when(groupService.findStudentCandidates(FIT_107.id()))
                .thenReturn(List.of(STUDENT_OF_OTHER_GROUP, STUDENT_WITHOUT_GROUP));

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(role)))
                .andExpect(model().attribute(GroupController.STUDENT_CANDIDATES_ATTRIBUTE,
                        List.of(STUDENT_OF_OTHER_GROUP, STUDENT_WITHOUT_GROUP)))
                .andExpect(content().string(containsString("Add student")))
                .andExpect(content().string(containsString(
                        fullName(STUDENT_OF_OTHER_GROUP) + " (" + STUDENT_OF_OTHER_GROUP.email() + ") - "
                                + displayName(ECO_201))))
                .andExpect(content().string(containsString(
                        fullName(STUDENT_WITHOUT_GROUP) + " (" + STUDENT_WITHOUT_GROUP.email() + ")")))
                .andExpect(content().string(containsString(removeUrl(FIT_107, ACTIVE_STUDENT))))
                .andExpect(content().string(containsString(removeUrl(FIT_107, INACTIVE_STUDENT))));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void details_shouldHideAddFormAndRemoveButtonsAndNotLoadCandidates_whenUserIsTeacherOrStudent(String role)
            throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist(GroupController.STUDENT_CANDIDATES_ATTRIBUTE))
                .andExpect(content().string(not(containsString("Add student"))))
                .andExpect(content().string(not(containsString("Remove"))))
                .andExpect(content().string(not(containsString("Actions"))));

        verify(groupService, never()).findStudentCandidates(any());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void details_shouldShowEveryStudentOfGroupReadOnly_whenUserIsTeacherOrStudent(String role) throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        ACTIVE_STUDENT.lastName() + " " + ACTIVE_STUDENT.firstName())))
                .andExpect(content().string(containsString(
                        INACTIVE_STUDENT.lastName() + " " + INACTIVE_STUDENT.firstName())));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void addStudent_shouldPassIdsToServiceAndRedirectToGroupPage_whenStudentIsChosen(String role) throws Exception {

        mockMvc.perform(addStudentRequest(FIT_107, STUDENT_OF_OTHER_GROUP).with(loggedIn(role)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(detailsUrl(FIT_107)))
                .andExpect(flash().attribute(GroupController.SUCCESS_ATTRIBUTE,
                        GroupMessage.STUDENT_ADDED.getKey()));

        verify(groupService).addStudent(FIT_107.id(), STUDENT_OF_OTHER_GROUP.id());

    }

    @Test
    void addStudent_shouldShowGroupPageWithErrorNearStudent_whenStudentIsNotChosen() throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);
        when(groupService.findStudentCandidates(FIT_107.id())).thenReturn(List.of(STUDENT_WITHOUT_GROUP));

        mockMvc.perform(post(detailsUrl(FIT_107) + STUDENTS_PATH).with(csrf()).with(loggedIn(STAFF))
                        .param(STUDENT_ID_PARAM, ""))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.DETAILS_VIEW))
                .andExpect(model().attributeHasFieldErrors(GroupController.STUDENT_FORM_ATTRIBUTE,
                        STUDENT_ID_PARAM))
                .andExpect(model().attribute(GroupController.GROUP_ATTRIBUTE, FIT_107_DETAILS))
                .andExpect(model().attribute(GroupController.STUDENT_CANDIDATES_ATTRIBUTE,
                        List.of(STUDENT_WITHOUT_GROUP)))
                .andExpect(content().string(containsString("is-invalid")))
                .andExpect(content().string(containsString("Choose a student.")));

        verify(groupService, never()).addStudent(any(), any());

    }

    @Test
    void addStudent_shouldShowGroupPageWithErrorNearStudent_whenStudentIsDeactivated() throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);
        doThrow(new StudentInactiveException(INACTIVE_STUDENT.id()))
                .when(groupService).addStudent(FIT_107.id(), INACTIVE_STUDENT.id());

        mockMvc.perform(addStudentRequest(FIT_107, INACTIVE_STUDENT).with(loggedIn(STAFF)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.DETAILS_VIEW))
                .andExpect(model().attributeHasFieldErrorCode(GroupController.STUDENT_FORM_ATTRIBUTE,
                        STUDENT_ID_PARAM, GroupController.STUDENT_INACTIVE_ERROR_CODE))
                .andExpect(content().string(containsString("This student is deactivated")));

    }

    @Test
    void addStudent_shouldReturnNotFound_whenGroupOrStudentDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("Student %d not found".formatted(STUDENT_WITHOUT_GROUP.id())))
                .when(groupService).addStudent(FIT_107.id(), STUDENT_WITHOUT_GROUP.id());

        mockMvc.perform(addStudentRequest(FIT_107, STUDENT_WITHOUT_GROUP).with(loggedIn(STAFF)))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void addStudent_shouldReturnForbiddenAndChangeNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(addStudentRequest(FIT_107, STUDENT_WITHOUT_GROUP).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void addStudent_shouldReturnForbiddenAndChangeNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(detailsUrl(FIT_107) + STUDENTS_PATH).with(loggedIn(STAFF))
                        .param(STUDENT_ID_PARAM, STUDENT_WITHOUT_GROUP.id().toString()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void addStudent_shouldRedirectToLoginAndChangeNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(addStudentRequest(FIT_107, STUDENT_WITHOUT_GROUP))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void removeStudent_shouldPassIdsToServiceAndRedirectToGroupPage_whenUserIsStaffAdminOrOwner(String role)
            throws Exception {

        mockMvc.perform(post(removeUrl(FIT_107, ACTIVE_STUDENT)).with(csrf()).with(loggedIn(role)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(detailsUrl(FIT_107)))
                .andExpect(flash().attribute(GroupController.SUCCESS_ATTRIBUTE,
                        GroupMessage.STUDENT_REMOVED.getKey()));

        verify(groupService).removeStudent(FIT_107.id(), ACTIVE_STUDENT.id());

    }

    @Test
    void removeStudent_shouldReturnNotFound_whenStudentIsNotInTheGroup() throws Exception {

        doThrow(new EntityNotFoundException("Student %d is not in group %d".formatted(
                ACTIVE_STUDENT.id(), FIT_107.id())))
                .when(groupService).removeStudent(FIT_107.id(), ACTIVE_STUDENT.id());

        mockMvc.perform(post(removeUrl(FIT_107, ACTIVE_STUDENT)).with(csrf()).with(loggedIn(STAFF)))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void removeStudent_shouldReturnForbiddenAndChangeNothing_whenUserIsTeacherOrStudent(String role)
            throws Exception {

        mockMvc.perform(post(removeUrl(FIT_107, ACTIVE_STUDENT)).with(csrf()).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void removeStudent_shouldReturnForbiddenAndChangeNothing_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(removeUrl(FIT_107, ACTIVE_STUDENT)).with(loggedIn(STAFF)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(groupService);

    }

    @Test
    void removeStudent_shouldRedirectToLoginAndChangeNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(post(removeUrl(FIT_107, ACTIVE_STUDENT)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void details_shouldReturnDetailsViewWithGroup_whenUserHasAnyRole(String role) throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.DETAILS_VIEW))
                .andExpect(model().attribute(GroupController.GROUP_ATTRIBUTE, FIT_107_DETAILS));

    }

    @Test
    void details_shouldShowStudentsWithStatusAndSubjects_whenGroupHasStudentsAndLessons() throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString(displayName(FIT_107))))
                .andExpect(content().string(containsString(FIT_107.facultyName())))
                .andExpect(content().string(containsString("Students: 2")))
                .andExpect(content().string(containsString(fullName(ACTIVE_STUDENT))))
                .andExpect(content().string(containsString(fullName(INACTIVE_STUDENT))))
                .andExpect(content().string(containsString("Inactive")))
                .andExpect(content().string(containsString(DATABASES.code())))
                .andExpect(content().string(containsString(DATABASES.departmentName())));

    }

    @Test
    void details_shouldShowEmptyMessages_whenGroupHasNoStudentsAndNoLessons() throws Exception {

        when(groupService.findDetails(ECO_201.id())).thenReturn(ECO_201_DETAILS);

        mockMvc.perform(get(detailsUrl(ECO_201)).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Students: 0")))
                .andExpect(content().string(containsString("There are no students in this group yet.")))
                .andExpect(content().string(containsString("No subjects yet.")));

    }

    @Test
    void details_shouldReturnNotFound_whenGroupDoesNotExist() throws Exception {

        when(groupService.findDetails(FIT_107.id()))
                .thenThrow(new EntityNotFoundException("Group %d not found".formatted(FIT_107.id())));

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(STUDENT)))
                .andExpect(status().isNotFound());

    }

    @Test
    void details_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(detailsUrl(FIT_107)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    private static RequestPostProcessor loggedIn(String role) {
        return user(currentUser(USERNAME, role));
    }

    private static MockHttpServletRequestBuilder createRequest(GroupForm form) {
        return post(LIST_URL).with(csrf())
                .param(NAME_PARAM, form.getName())
                .param(FACULTY_ID_PARAM, form.getFacultyId().toString());
    }

    private static MockHttpServletRequestBuilder updateRequest(GroupRow group, GroupForm form) {
        return post(detailsUrl(group)).with(csrf())
                .param(NAME_PARAM, form.getName())
                .param(FACULTY_ID_PARAM, form.getFacultyId().toString());
    }

    private static GroupForm groupForm(String name, Long facultyId) {

        GroupForm form = new GroupForm();
        form.setName(name);
        form.setFacultyId(facultyId);

        return form;

    }

    private static MockHttpServletRequestBuilder addStudentRequest(GroupRow group, StudentRow student) {
        return post(detailsUrl(group) + STUDENTS_PATH).with(csrf())
                .param(STUDENT_ID_PARAM, student.id().toString());
    }

    private static String deleteUrl(GroupRow group) {
        return detailsUrl(group) + "/delete";
    }

    private static String removeUrl(GroupRow group, StudentRow student) {
        return detailsUrl(group) + STUDENTS_PATH + "/" + student.id() + "/remove";
    }

    private static String detailsUrl(GroupRow group) {
        return LIST_URL + "/" + group.id();
    }

    private static String displayName(GroupRow group) {
        return group.facultyShortName() + "-" + group.name();
    }

    private static GroupDetails details(GroupRow group, List<StudentRow> students, List<SubjectRow> subjects) {
        return new GroupDetails(group.id(), group.facultyShortName(), group.name(), group.facultyName(), students,
                subjects);
    }

    private static String fullName(StudentRow student) {
        return student.lastName() + " " + student.firstName();
    }

}
