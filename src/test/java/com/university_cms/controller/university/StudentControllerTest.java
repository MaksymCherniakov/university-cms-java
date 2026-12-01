package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.controller.enums.message.StudentMessage;
import com.university_cms.dto.form.university.StudentForm;
import com.university_cms.dto.row.university.GroupOption;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.exception.university.StudentHasOtherRolesException;
import com.university_cms.exception.university.StudentInactiveException;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.security.WithCurrentUser;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.StudentService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(StudentController.class)
@Import(SecurityConfig.class)
@WithCurrentUser(roles = "STAFF")
class StudentControllerTest {

    private static final GroupOption FIT_107 = new GroupOption(5L, "FIT-107");

    private static final StudentRow SHEVCHENKO = new StudentRow(1L, "Olena", "Shevchenko", "olena.shevchenko@example.com", FIT_107.id(), "FIT", "107", true);
    private static final StudentRow BONDAR     = new StudentRow(2L, "Petro", "Bondar", "petro.bondar@example.com", null, null, null, true);
    private static final StudentRow TKACHENKO  = new StudentRow(3L, "Ivan", "Tkachenko", "ivan.tkachenko@example.com", null, null, null, false);

    private static final Pageable FIRST_PAGE  = PageRequest.of(0, 20);
    private static final Pageable SECOND_PAGE = FIRST_PAGE.next();

    private static final Page<StudentRow> ONE_PAGE      = new PageImpl<>(List.of(BONDAR, SHEVCHENKO), FIRST_PAGE, 2);
    private static final Page<StudentRow> MIDDLE_PAGE   = new PageImpl<>(List.of(SHEVCHENKO), SECOND_PAGE, 41);
    private static final Page<StudentRow> NO_STUDENTS   = new PageImpl<>(List.of(), FIRST_PAGE, 0);
    private static final Page<StudentRow> ONLY_INACTIVE = new PageImpl<>(List.of(TKACHENKO), FIRST_PAGE, 1);

    private static final String ASSIGN_URL = "/students/" + SHEVCHENKO.id() + "/group";
    private static final String REMOVE_URL = ASSIGN_URL + "/remove";
    private static final String EDIT_URL   = "/students/" + SHEVCHENKO.id();
    private static final String DELETE_URL = EDIT_URL + "/delete";

    private static final String SENT_PAGE   = String.valueOf(SECOND_PAGE.getPageNumber());
    private static final String RETURN_URL  = "/students?group=" + StudentService.WITHOUT_GROUP + "&page=" + SENT_PAGE;
    private static final String DEFAULT_URL = "/students?group=" + StudentService.ALL_GROUPS + "&page=0";

    private static final String GROUP_ID_FIELD = "groupId";

    private static final StudentRow NEW_STUDENT =
            new StudentRow(null, "Maria", "Melnyk", "maria.melnyk@example.com", FIT_107.id(), null, null, true);

    private static final String FIRST_NAME_FIELD = "firstName";
    private static final String LAST_NAME_FIELD  = "lastName";
    private static final String EMAIL_FIELD      = "email";

    private static final String ASSIGN_BUTTON   = "data-student-id=";
    private static final String EDIT_BUTTON     = "data-edit-student-id=";
    private static final String DELETE_BUTTON   = "data-delete-student-id=";
    private static final String DELETE_MODAL    = "id=\"studentDeleteModal\"";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private GroupService groupService;

    @Test
    void list_shouldShowFirstPageOfAllStudentsWithGroupsForFilter_whenNoParametersAreGiven() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);
        when(groupService.findAllOptions()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(view().name(StudentController.LIST_VIEW))
                .andExpect(model().attribute(StudentController.STUDENT_PAGE_ATTRIBUTE, ONE_PAGE))
                .andExpect(model().attribute(StudentController.GROUPS_ATTRIBUTE, List.of(FIT_107)))
                .andExpect(model().attribute(StudentController.GROUP_FILTER_ATTRIBUTE, StudentService.ALL_GROUPS))
                .andExpect(content().string(containsString(SHEVCHENKO.email())))
                .andExpect(content().string(containsString(FIT_107.displayName())));

    }

    @Test
    void list_shouldPassFilterAndPageToService_whenParametersAreGiven() throws Exception {

        String groupFilter = FIT_107.id().toString();

        when(studentService.findPage(groupFilter, SECOND_PAGE.getPageNumber())).thenReturn(MIDDLE_PAGE);

        mockMvc.perform(get("/students")
                        .param("group", groupFilter)
                        .param("page", String.valueOf(SECOND_PAGE.getPageNumber())))
                .andExpect(status().isOk())
                .andExpect(model().attribute(StudentController.STUDENT_PAGE_ATTRIBUTE, MIDDLE_PAGE))
                .andExpect(model().attribute(StudentController.GROUP_FILTER_ATTRIBUTE, groupFilter));

    }

    @Test
    void list_shouldShowLinksToOtherPagesThatKeepFilter_whenThereAreSeveralPages() throws Exception {

        String groupFilter = FIT_107.id().toString();
        String pageLink    = "/students?group=" + groupFilter + "&amp;page=";

        when(studentService.findPage(groupFilter, SECOND_PAGE.getPageNumber())).thenReturn(MIDDLE_PAGE);

        mockMvc.perform(get("/students")
                        .param("group", groupFilter)
                        .param("page", String.valueOf(SECOND_PAGE.getPageNumber())))
                .andExpect(content().string(containsString(pageLink + FIRST_PAGE.getPageNumber())))
                .andExpect(content().string(containsString(pageLink + SECOND_PAGE.next().getPageNumber())))
                .andExpect(content().string(containsString("Next")));

    }

    @Test
    void list_shouldContinueRowNumbersFromPreviousPages_whenLaterPageIsShown() throws Exception {

        int firstRowNumber = SECOND_PAGE.getPageSize() + 1;

        when(studentService.findPage(StudentService.ALL_GROUPS, SECOND_PAGE.getPageNumber())).thenReturn(MIDDLE_PAGE);

        mockMvc.perform(get("/students").param("page", String.valueOf(SECOND_PAGE.getPageNumber())))
                .andExpect(content().string(containsString("<td>" + firstRowNumber + "</td>")));

    }

    @Test
    void list_shouldNotShowLinksToPages_whenAllStudentsFitOnOnePage() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(not(containsString("pagination"))));

    }

    @Test
    void list_shouldShowNoStudentsMessage_whenThereAreNoStudentsAtAll() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(NO_STUDENTS);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(containsString("There are no students yet.")));

    }

    @Test
    void list_shouldShowFilterMessage_whenFilterFindsNoStudents() throws Exception {

        when(studentService.findPage(StudentService.WITHOUT_GROUP, 0)).thenReturn(NO_STUDENTS);

        mockMvc.perform(get("/students").param("group", StudentService.WITHOUT_GROUP))
                .andExpect(content().string(containsString("No students found for this filter.")))
                .andExpect(content().string(not(containsString("There are no students yet."))));

    }

    @Test
    void list_shouldReturnNotFound_whenFilterIsNotKnown() throws Exception {

        String unknownFilter = "abc";

        when(studentService.findPage(unknownFilter, 0)).thenThrow(new EntityNotFoundException(unknownFilter));

        mockMvc.perform(get("/students").param("group", unknownFilter))
                .andExpect(status().isNotFound());

    }

    @Test
    void list_shouldReturnBadRequest_whenPageIsNotNumber() throws Exception {

        mockMvc.perform(get("/students").param("page", "abc"))
                .andExpect(status().isBadRequest());

    }

    @Test
    void list_shouldShowAssignButtonWithCurrentGroupOfStudent_whenStudentIsActive() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(containsString(ASSIGN_BUTTON + "\"" + SHEVCHENKO.id() + "\"")))
                .andExpect(content().string(containsString("data-student-group-id=\"" + FIT_107.id() + "\"")))
                .andExpect(content().string(containsString("id=\"studentGroupModal\"")));

    }

    @Test
    void list_shouldNotShowAssignButton_whenStudentIsDeactivated() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONLY_INACTIVE);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(containsString(TKACHENKO.email())))
                .andExpect(content().string(not(containsString(ASSIGN_BUTTON))));

    }

    @Test
    void assignGroup_shouldAddStudentToGroupAndReturnToSameFilterAndPage_whenGroupIsChosen() throws Exception {

        mockMvc.perform(post(ASSIGN_URL).with(csrf())
                        .param(GROUP_ID_FIELD, FIT_107.id().toString())
                        .param(StudentController.GROUP_PARAMETER, StudentService.WITHOUT_GROUP)
                        .param(StudentController.PAGE_PARAMETER, SENT_PAGE))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(RETURN_URL))
                .andExpect(flash().attribute(StudentController.SUCCESS_ATTRIBUTE,
                        StudentMessage.GROUP_ASSIGNED.getKey()));

        verify(groupService).addStudent(FIT_107.id(), SHEVCHENKO.id());

    }

    @Test
    void assignGroup_shouldReturnToFirstPageOfAllStudents_whenFormSendsNoFilter() throws Exception {

        mockMvc.perform(post(ASSIGN_URL).with(csrf()).param(GROUP_ID_FIELD, FIT_107.id().toString()))
                .andExpect(redirectedUrl(DEFAULT_URL));

    }

    @Test
    void assignGroup_shouldShowErrorAndNotCallService_whenGroupIsNotChosen() throws Exception {

        mockMvc.perform(post(ASSIGN_URL).with(csrf()))
                .andExpect(redirectedUrl(DEFAULT_URL))
                .andExpect(flash().attribute(StudentController.ERROR_ATTRIBUTE,
                        StudentMessage.GROUP_NOT_CHOSEN.getKey()));

        verify(groupService, never()).addStudent(any(), any());

    }

    @Test
    void assignGroup_shouldShowError_whenStudentIsDeactivated() throws Exception {

        doThrow(new StudentInactiveException(SHEVCHENKO.id()))
                .when(groupService).addStudent(FIT_107.id(), SHEVCHENKO.id());

        mockMvc.perform(post(ASSIGN_URL).with(csrf()).param(GROUP_ID_FIELD, FIT_107.id().toString()))
                .andExpect(redirectedUrl(DEFAULT_URL))
                .andExpect(flash().attribute(StudentController.ERROR_ATTRIBUTE, StudentMessage.INACTIVE.getKey()))
                .andExpect(flash().attributeCount(1));

    }

    @Test
    void assignGroup_shouldReturnNotFound_whenGroupOrStudentDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("not found"))
                .when(groupService).addStudent(FIT_107.id(), SHEVCHENKO.id());

        mockMvc.perform(post(ASSIGN_URL).with(csrf()).param(GROUP_ID_FIELD, FIT_107.id().toString()))
                .andExpect(status().isNotFound());

    }

    @Test
    void assignGroup_shouldReturnForbidden_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(ASSIGN_URL).param(GROUP_ID_FIELD, FIT_107.id().toString()))
                .andExpect(status().isForbidden());

        verify(groupService, never()).addStudent(any(), any());

    }

    @Test
    void removeGroup_shouldRemoveStudentFromCurrentGroupAndReturnToSameFilterAndPage_whenStudentIsInGroup()
            throws Exception {

        mockMvc.perform(post(REMOVE_URL).with(csrf())
                        .param(GROUP_ID_FIELD, FIT_107.id().toString())
                        .param(StudentController.GROUP_PARAMETER, StudentService.WITHOUT_GROUP)
                        .param(StudentController.PAGE_PARAMETER, SENT_PAGE))
                .andExpect(redirectedUrl(RETURN_URL))
                .andExpect(flash().attribute(StudentController.SUCCESS_ATTRIBUTE,
                        StudentMessage.GROUP_REMOVED.getKey()));

        verify(groupService).removeStudent(FIT_107.id(), SHEVCHENKO.id());

    }

    @Test
    void removeGroup_shouldReturnNotFound_whenStudentIsNotInThisGroup() throws Exception {

        doThrow(new EntityNotFoundException("not in group"))
                .when(groupService).removeStudent(FIT_107.id(), SHEVCHENKO.id());

        mockMvc.perform(post(REMOVE_URL).with(csrf()).param(GROUP_ID_FIELD, FIT_107.id().toString()))
                .andExpect(status().isNotFound());

    }

    @Test
    void removeGroup_shouldShowErrorAndNotCallService_whenGroupIsNotSent() throws Exception {

        mockMvc.perform(post(REMOVE_URL).with(csrf()))
                .andExpect(flash().attribute(StudentController.ERROR_ATTRIBUTE,
                        StudentMessage.GROUP_NOT_CHOSEN.getKey()));

        verify(groupService, never()).removeStudent(any(), any());

    }

    @Test
    void list_shouldGiveEmptyFormAndShowCreateButtonAndWindow_whenUserMayCreateStudents() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(get("/students"))
                .andExpect(model().attributeExists(StudentController.FORM_ATTRIBUTE))
                .andExpect(model().attributeDoesNotExist(StudentController.OPEN_MODAL_ATTRIBUTE))
                .andExpect(content().string(containsString("data-bs-target=\"#studentModal\"")))
                .andExpect(content().string(containsString("id=\"studentModal\"")));

    }

    @Test
    void create_shouldCreateStudentWithTypedDataAndReturnToSameFilterAndPage_whenFormIsValid() throws Exception {

        ArgumentCaptor<StudentForm> savedForm = ArgumentCaptor.forClass(StudentForm.class);

        mockMvc.perform(newStudentRequest(NEW_STUDENT.groupId().toString())
                        .param(StudentController.GROUP_PARAMETER, StudentService.WITHOUT_GROUP)
                        .param(StudentController.PAGE_PARAMETER, SENT_PAGE))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(RETURN_URL))
                .andExpect(flash().attribute(StudentController.SUCCESS_ATTRIBUTE, StudentMessage.CREATED.getKey()));

        verify(studentService).create(savedForm.capture());
        assertThat(savedForm.getValue().getFirstName()).isEqualTo(NEW_STUDENT.firstName());
        assertThat(savedForm.getValue().getLastName()).isEqualTo(NEW_STUDENT.lastName());
        assertThat(savedForm.getValue().getEmail()).isEqualTo(NEW_STUDENT.email());
        assertThat(savedForm.getValue().getGroupId()).isEqualTo(NEW_STUDENT.groupId());

    }

    @Test
    void create_shouldCreateStudentWithoutGroup_whenNoGroupIsChosen() throws Exception {

        ArgumentCaptor<StudentForm> savedForm = ArgumentCaptor.forClass(StudentForm.class);

        mockMvc.perform(newStudentRequest(""))
                .andExpect(redirectedUrl(DEFAULT_URL));

        verify(studentService).create(savedForm.capture());
        assertThat(savedForm.getValue().getGroupId()).isNull();

    }

    @Test
    void create_shouldShowListWithOpenWindowErrorsAndTypedValues_whenFieldsAreEmptyOrWrong() throws Exception {

        String wrongEmail = "not-an-email";

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(post("/students").with(csrf())
                        .param(FIRST_NAME_FIELD, "")
                        .param(LAST_NAME_FIELD, NEW_STUDENT.lastName())
                        .param(EMAIL_FIELD, wrongEmail))
                .andExpect(status().isOk())
                .andExpect(view().name(StudentController.LIST_VIEW))
                .andExpect(model().attribute(StudentController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attributeHasFieldErrors(StudentController.FORM_ATTRIBUTE, FIRST_NAME_FIELD,
                        EMAIL_FIELD))
                .andExpect(content().string(containsString("value=\"" + NEW_STUDENT.lastName() + "\"")))
                .andExpect(content().string(containsString("value=\"" + wrongEmail + "\"")))
                .andExpect(content().string(containsString("data-open=\"true\"")));

        verify(studentService, never()).create(any());

    }

    @Test
    void create_shouldShowErrorNearEmailAndKeepWindowOpen_whenEmailIsTaken() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);
        doThrow(new EmailTakenException(NEW_STUDENT.email(), null)).when(studentService).create(any());

        mockMvc.perform(newStudentRequest(NEW_STUDENT.groupId().toString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute(StudentController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attributeHasFieldErrorCode(StudentController.FORM_ATTRIBUTE, EMAIL_FIELD,
                        StudentController.EMAIL_TAKEN_ERROR_CODE))
                .andExpect(content().string(containsString("A user with this email already exists.")));

    }

    @Test
    void create_shouldReturnNotFound_whenGroupDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("not found")).when(studentService).create(any());

        mockMvc.perform(newStudentRequest(NEW_STUDENT.groupId().toString()))
                .andExpect(status().isNotFound());

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void list_shouldShowEditButtonWithDataOfStudent_whenUserIsAdmin() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(containsString(EDIT_BUTTON + "\"" + SHEVCHENKO.id() + "\"")))
                .andExpect(content().string(containsString("data-edit-student-email=\"" + SHEVCHENKO.email() + "\"")));

    }

    @Test
    void list_shouldNotShowEditButton_whenUserIsStaff() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(not(containsString(EDIT_BUTTON))));

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void update_shouldChangeDataOfStudentAndReturnToSameFilterAndPage_whenFormIsValid() throws Exception {

        ArgumentCaptor<StudentForm> changedForm = ArgumentCaptor.forClass(StudentForm.class);

        mockMvc.perform(editStudentRequest()
                        .param(StudentController.GROUP_PARAMETER, StudentService.WITHOUT_GROUP)
                        .param(StudentController.PAGE_PARAMETER, SENT_PAGE))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(RETURN_URL))
                .andExpect(flash().attribute(StudentController.SUCCESS_ATTRIBUTE, StudentMessage.UPDATED.getKey()));

        verify(studentService).update(eq(SHEVCHENKO.id()), changedForm.capture());
        assertThat(changedForm.getValue().getFirstName()).isEqualTo(NEW_STUDENT.firstName());
        assertThat(changedForm.getValue().getLastName()).isEqualTo(NEW_STUDENT.lastName());
        assertThat(changedForm.getValue().getEmail()).isEqualTo(NEW_STUDENT.email());

    }

    @Test
    @WithCurrentUser(roles = "OWNER")
    void update_shouldChangeDataOfStudent_whenUserIsOwner() throws Exception {

        mockMvc.perform(editStudentRequest())
                .andExpect(redirectedUrl(DEFAULT_URL));

        verify(studentService).update(eq(SHEVCHENKO.id()), any());

    }

    @Test
    void update_shouldReturnForbiddenAndChangeNothing_whenUserIsStaff() throws Exception {

        mockMvc.perform(editStudentRequest())
                .andExpect(status().isForbidden());

        verify(studentService, never()).update(any(), any());

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void update_shouldShowEditWindowWithErrorsAndTypedValues_whenFieldIsEmpty() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(post(EDIT_URL).with(csrf())
                        .param(FIRST_NAME_FIELD, NEW_STUDENT.firstName())
                        .param(LAST_NAME_FIELD, "")
                        .param(EMAIL_FIELD, NEW_STUDENT.email()))
                .andExpect(status().isOk())
                .andExpect(view().name(StudentController.LIST_VIEW))
                .andExpect(model().attribute(StudentController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attribute(StudentController.STUDENT_ID_ATTRIBUTE, SHEVCHENKO.id()))
                .andExpect(model().attributeHasFieldErrors(StudentController.FORM_ATTRIBUTE, LAST_NAME_FIELD))
                .andExpect(content().string(containsString("action=\"" + EDIT_URL + "\"")))
                .andExpect(content().string(containsString("Edit student")))
                .andExpect(content().string(containsString("value=\"" + NEW_STUDENT.firstName() + "\"")));

        verify(studentService, never()).update(any(), any());

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void update_shouldShowErrorNearEmailInEditWindow_whenEmailIsTaken() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);
        doThrow(new EmailTakenException(NEW_STUDENT.email(), null))
                .when(studentService).update(eq(SHEVCHENKO.id()), any());

        mockMvc.perform(editStudentRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(StudentController.STUDENT_ID_ATTRIBUTE, SHEVCHENKO.id()))
                .andExpect(model().attributeHasFieldErrorCode(StudentController.FORM_ATTRIBUTE, EMAIL_FIELD,
                        StudentController.EMAIL_TAKEN_ERROR_CODE))
                .andExpect(content().string(containsString("A user with this email already exists.")));

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void update_shouldReturnNotFound_whenStudentDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("not found")).when(studentService).update(eq(SHEVCHENKO.id()), any());

        mockMvc.perform(editStudentRequest())
                .andExpect(status().isNotFound());

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void list_shouldShowDeleteButtonAndWindow_whenUserIsAdmin() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(containsString(DELETE_BUTTON + "\"" + SHEVCHENKO.id() + "\"")))
                .andExpect(content().string(containsString(DELETE_MODAL)));

    }

    @Test
    void list_shouldNotShowDeleteButtonAndWindow_whenUserIsStaff() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(not(containsString(DELETE_BUTTON))))
                .andExpect(content().string(not(containsString(DELETE_MODAL))));

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void delete_shouldDeleteStudentAndReturnToSameFilterAndPage_whenUserIsAdmin() throws Exception {

        mockMvc.perform(post(DELETE_URL).with(csrf())
                        .param(StudentController.GROUP_PARAMETER, StudentService.WITHOUT_GROUP)
                        .param(StudentController.PAGE_PARAMETER, SENT_PAGE))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(RETURN_URL))
                .andExpect(flash().attribute(StudentController.SUCCESS_ATTRIBUTE, StudentMessage.DELETED.getKey()));

        verify(studentService).delete(SHEVCHENKO.id());

    }

    @Test
    @WithCurrentUser(roles = "OWNER")
    void delete_shouldDeleteStudent_whenUserIsOwner() throws Exception {

        mockMvc.perform(post(DELETE_URL).with(csrf()))
                .andExpect(redirectedUrl(DEFAULT_URL));

        verify(studentService).delete(SHEVCHENKO.id());

    }

    @Test
    void delete_shouldReturnForbiddenAndDeleteNothing_whenUserIsStaff() throws Exception {

        mockMvc.perform(post(DELETE_URL).with(csrf()))
                .andExpect(status().isForbidden());

        verify(studentService, never()).delete(any());

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void delete_shouldShowMessage_whenAccountOfStudentHasOtherRoles() throws Exception {

        doThrow(new StudentHasOtherRolesException(SHEVCHENKO.id())).when(studentService).delete(SHEVCHENKO.id());

        mockMvc.perform(post(DELETE_URL).with(csrf()))
                .andExpect(redirectedUrl(DEFAULT_URL))
                .andExpect(flash().attribute(StudentController.ERROR_ATTRIBUTE,
                        StudentMessage.HAS_OTHER_ROLES.getKey()))
                .andExpect(flash().attributeCount(1));

    }

    @Test
    @WithCurrentUser(roles = "ADMIN")
    void delete_shouldReturnNotFound_whenStudentDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("not found")).when(studentService).delete(SHEVCHENKO.id());

        mockMvc.perform(post(DELETE_URL).with(csrf()))
                .andExpect(status().isNotFound());

    }

    private static MockHttpServletRequestBuilder newStudentRequest(String groupId) {
        return post("/students").with(csrf())
                .param(FIRST_NAME_FIELD, NEW_STUDENT.firstName())
                .param(LAST_NAME_FIELD, NEW_STUDENT.lastName())
                .param(EMAIL_FIELD, NEW_STUDENT.email())
                .param(GROUP_ID_FIELD, groupId);
    }

    private static MockHttpServletRequestBuilder editStudentRequest() {
        return post(EDIT_URL).with(csrf())
                .param(FIRST_NAME_FIELD, NEW_STUDENT.firstName())
                .param(LAST_NAME_FIELD, NEW_STUDENT.lastName())
                .param(EMAIL_FIELD, NEW_STUDENT.email());
    }

}
