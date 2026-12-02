package com.university_cms.controller.user;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.form.user.NewUserForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.dto.row.user.UserRow;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.exception.user.RoleChangeNotAllowedException;
import com.university_cms.exception.user.UserChangeNotAllowedException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.security.TestCurrentUsers;
import com.university_cms.security.WithCurrentUser;
import com.university_cms.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AdminUserController.class)
@Import(SecurityConfig.class)
@WithCurrentUser(roles = "ADMIN")
class AdminUserControllerTest {

    private static final Long USER_ID = 7L;

    private static final UserRow IVAN = new UserRow(USER_ID, "ivan.petrenko@university.example", "Ivan Petrenko",
            true, List.of(RoleName.STUDENT), false);
    private static final UserRow OWNER = new UserRow(1L, "owner@university.example", "Main Owner",
            true, List.of(RoleName.OWNER), true);

    private static final UserRow INACTIVE_USER = new UserRow(8L, "olena.shevchenko@university.example",
            "Olena Shevchenko", false, List.of(RoleName.STAFF), false);

    /** The row of the administrator who is logged in: the buttons that would act on themselves are hidden. */
    private static final UserRow CURRENT_USER_ROW = new UserRow(TestCurrentUsers.ID, "anna.admin@university.example",
            "Anna Admin", true, List.of(RoleName.ADMIN), false);

    private final NewUserForm newUserForm = newUserForm();

    private final UserDataForm userDataForm = userDataForm();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void list_shouldReturnListViewWithUsers_whenUsersExist() throws Exception {

        when(userService.findAllRows()).thenReturn(List.of(OWNER, IVAN));

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(view().name(AdminUserController.LIST_VIEW))
                .andExpect(model().attribute(AdminUserController.USERS_ATTRIBUTE, List.of(OWNER, IVAN)))
                .andExpect(content().string(containsString("ivan.petrenko@university.example")));

    }

    @Test
    void list_shouldOfferToAddStaffAndAdmin_whenUserHasNeitherRole() throws Exception {

        when(userService.findAllRows()).thenReturn(List.of(IVAN));

        mockMvc.perform(get("/admin/users"))
                .andExpect(content().string(containsString("/admin/users/7/roles/STAFF\"")))
                .andExpect(content().string(containsString("/admin/users/7/roles/ADMIN\"")));

    }

    @Test
    void list_shouldOfferToRemoveRole_whenUserHasTheRole() throws Exception {

        UserRow staff = new UserRow(USER_ID, "staff@university.example", "Olha Staff", true,
                List.of(RoleName.STAFF), false);
        when(userService.findAllRows()).thenReturn(List.of(staff));

        mockMvc.perform(get("/admin/users"))
                .andExpect(content().string(containsString("/admin/users/7/roles/STAFF/remove")));

    }

    @Test
    void list_shouldNotOfferRoleChanges_whenUserIsOwner() throws Exception {

        when(userService.findAllRows()).thenReturn(List.of(OWNER));

        mockMvc.perform(get("/admin/users"))
                .andExpect(content().string(not(containsString("/admin/users/1/roles/"))));

    }

    @Test
    void addRole_shouldAddRoleAndRedirectToList_whenRequestHasCsrfToken() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/roles/{role}", USER_ID, "STAFF").with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"));

        verify(userService).addRole(USER_ID, RoleName.STAFF);

    }

    @Test
    void removeRole_shouldRemoveRoleAndRedirectToList_whenRequestHasCsrfToken() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/roles/{role}/remove", USER_ID, "ADMIN").with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"));

        verify(userService).removeRole(USER_ID, RoleName.ADMIN);

    }

    @Test
    void addRole_shouldRedirectWithErrorMessage_whenRoleChangeIsNotAllowed() throws Exception {

        doThrow(new RoleChangeNotAllowedException("The roles of the OWNER cannot be changed"))
                .when(userService).addRole(USER_ID, RoleName.STAFF);

        mockMvc.perform(post("/admin/users/{id}/roles/{role}", USER_ID, "STAFF").with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(AdminUserController.ERROR_ATTRIBUTE,
                        "The roles of the OWNER cannot be changed"));

    }

    @Test
    void addRole_shouldReturnForbidden_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/roles/{role}", USER_ID, "STAFF"))
                .andExpect(status().isForbidden());

    }

    @Test
    @WithCurrentUser(roles = "STAFF")
    void addRole_shouldReturnForbidden_whenUserIsStaff() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/roles/{role}", USER_ID, "ADMIN").with(csrf()))
                .andExpect(status().isForbidden());

    }

    @Test
    void list_shouldOfferEditDeactivateAndResetPassword_whenUserIsAnotherActiveUser() throws Exception {

        when(userService.findAllRows()).thenReturn(List.of(IVAN));

        mockMvc.perform(get("/admin/users"))
                .andExpect(content().string(containsString("/admin/users/7/edit")))
                .andExpect(content().string(containsString("/admin/users/7/deactivate")))
                .andExpect(content().string(containsString("/admin/users/7/reset-password")))
                .andExpect(content().string(not(containsString("/admin/users/7/activate"))));

    }

    @Test
    void list_shouldOfferActivate_whenUserIsDeactivated() throws Exception {

        when(userService.findAllRows()).thenReturn(List.of(INACTIVE_USER));

        mockMvc.perform(get("/admin/users"))
                .andExpect(content().string(containsString("/admin/users/8/activate")))
                .andExpect(content().string(not(containsString("/admin/users/8/deactivate"))));

    }

    @Test
    void list_shouldNotOfferDeactivateOrResetPassword_whenRowIsTheLoggedInUser() throws Exception {

        when(userService.findAllRows()).thenReturn(List.of(CURRENT_USER_ROW));

        mockMvc.perform(get("/admin/users"))
                .andExpect(content().string(containsString("/admin/users/1/edit")))
                .andExpect(content().string(not(containsString("/admin/users/1/deactivate"))))
                .andExpect(content().string(not(containsString("/admin/users/1/reset-password"))));

    }

    @Test
    void list_shouldOfferNoActionsExceptMessage_whenRowIsOwner() throws Exception {

        when(userService.findAllRows()).thenReturn(List.of(OWNER));

        mockMvc.perform(get("/admin/users"))
                .andExpect(content().string(not(containsString("/admin/users/1/edit"))))
                .andExpect(content().string(not(containsString("/admin/users/1/deactivate"))));

    }

    @Test
    void newForm_shouldReturnFormViewWithAssignableRoles_whenUserIsAdmin() throws Exception {

        mockMvc.perform(get("/admin/users/new"))
                .andExpect(status().isOk())
                .andExpect(view().name(AdminUserController.FORM_VIEW))
                .andExpect(model().attributeExists(AdminUserController.FORM_ATTRIBUTE))
                .andExpect(model().attribute(AdminUserController.ASSIGNABLE_ROLES_ATTRIBUTE,
                        UserService.ASSIGNABLE_ROLES));

    }

    @Test
    void create_shouldCreateUserAndRedirectToList_whenFormIsValid() throws Exception {

        mockMvc.perform(newUserRequest(Map.of()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(AdminUserController.SUCCESS_ATTRIBUTE,
                        AdminUserController.USER_CREATED_MESSAGE));

        ArgumentCaptor<NewUserForm> form = ArgumentCaptor.forClass(NewUserForm.class);
        verify(userService).createStaffOrAdmin(form.capture());
        assertThat(form.getValue().getEmail()).isEqualTo(newUserForm.getEmail());
        assertThat(form.getValue().getRole()).isEqualTo(newUserForm.getRole());

    }

    @ParameterizedTest
    @CsvSource({
            "firstName, ' '",
            "lastName,  ''",
            "email,     not-an-email",
            "email,     ''",
            "role,      ''"
    })
    void create_shouldShowErrorNearFieldAndSaveNothing_whenFieldIsWrong(String field, String value) throws Exception {

        mockMvc.perform(newUserRequest(Map.of(field, value)))
                .andExpect(status().isOk())
                .andExpect(view().name(AdminUserController.FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(AdminUserController.FORM_ATTRIBUTE, field));

        verify(userService, never()).createStaffOrAdmin(any(NewUserForm.class));

    }

    @Test
    void create_shouldShowErrorNearEmail_whenEmailIsTaken() throws Exception {

        doThrow(new EmailTakenException(newUserForm.getEmail(), null)).when(userService)
                .createStaffOrAdmin(any(NewUserForm.class));

        mockMvc.perform(newUserRequest(Map.of()))
                .andExpect(status().isOk())
                .andExpect(view().name(AdminUserController.FORM_VIEW))
                .andExpect(model().attributeHasFieldErrorCode(AdminUserController.FORM_ATTRIBUTE, "email",
                        AdminUserController.EMAIL_TAKEN_ERROR_CODE));

    }

    @Test
    @WithCurrentUser(roles = "STAFF")
    void create_shouldReturnForbidden_whenUserIsStaff() throws Exception {

        mockMvc.perform(newUserRequest(Map.of()))
                .andExpect(status().isForbidden());

        verify(userService, never()).createStaffOrAdmin(any(NewUserForm.class));

    }

    @Test
    void editForm_shouldReturnFormViewWithDataOfUser_whenUserCanBeEdited() throws Exception {

        when(userService.findDataForm(USER_ID)).thenReturn(userDataForm);

        mockMvc.perform(get("/admin/users/{id}/edit", USER_ID))
                .andExpect(status().isOk())
                .andExpect(view().name(AdminUserController.FORM_VIEW))
                .andExpect(model().attribute(AdminUserController.FORM_ATTRIBUTE, userDataForm))
                .andExpect(model().attribute(AdminUserController.USER_ID_ATTRIBUTE, USER_ID));

    }

    @Test
    void editForm_shouldRedirectWithErrorMessage_whenUserIsOwner() throws Exception {

        when(userService.findDataForm(USER_ID))
                .thenThrow(new UserChangeNotAllowedException("The OWNER cannot be changed"));

        mockMvc.perform(get("/admin/users/{id}/edit", USER_ID))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(AdminUserController.ERROR_ATTRIBUTE, "The OWNER cannot be changed"));

    }

    @Test
    void update_shouldSaveDataAndRedirectToList_whenFormIsValid() throws Exception {

        mockMvc.perform(editRequest(Map.of()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(AdminUserController.SUCCESS_ATTRIBUTE,
                        AdminUserController.USER_UPDATED_MESSAGE));

        ArgumentCaptor<UserDataForm> form = ArgumentCaptor.forClass(UserDataForm.class);
        verify(userService).updateData(eq(USER_ID), form.capture());
        assertThat(form.getValue().getEmail()).isEqualTo(userDataForm.getEmail());

    }

    @ParameterizedTest
    @CsvSource({
            "firstName, ' '",
            "lastName,  ''",
            "email,     not-an-email"
    })
    void update_shouldShowErrorNearFieldAndSaveNothing_whenFieldIsWrong(String field, String value) throws Exception {

        mockMvc.perform(editRequest(Map.of(field, value)))
                .andExpect(status().isOk())
                .andExpect(view().name(AdminUserController.FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(AdminUserController.FORM_ATTRIBUTE, field))
                .andExpect(model().attribute(AdminUserController.USER_ID_ATTRIBUTE, USER_ID));

        verify(userService, never()).updateData(any(Long.class), any(UserDataForm.class));

    }

    @Test
    void update_shouldShowErrorNearEmail_whenEmailIsTaken() throws Exception {

        doThrow(new EmailTakenException(userDataForm.getEmail(), null)).when(userService)
                .updateData(eq(USER_ID), any(UserDataForm.class));

        mockMvc.perform(editRequest(Map.of()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode(AdminUserController.FORM_ATTRIBUTE, "email",
                        AdminUserController.EMAIL_TAKEN_ERROR_CODE));

    }

    @Test
    void deactivate_shouldDeactivateUserAndRedirectToList_whenRequestHasCsrfToken() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/deactivate", USER_ID).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(AdminUserController.SUCCESS_ATTRIBUTE,
                        AdminUserController.USER_DEACTIVATED_MESSAGE));

        verify(userService).deactivate(USER_ID, TestCurrentUsers.ID);

    }

    @Test
    void deactivate_shouldRedirectWithErrorMessage_whenDeactivationIsNotAllowed() throws Exception {

        doThrow(new UserChangeNotAllowedException("Nobody can deactivate themselves")).when(userService)
                .deactivate(USER_ID, TestCurrentUsers.ID);

        mockMvc.perform(post("/admin/users/{id}/deactivate", USER_ID).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(AdminUserController.ERROR_ATTRIBUTE,
                        "Nobody can deactivate themselves"));

    }

    @Test
    void activate_shouldActivateUserAndRedirectToList_whenRequestHasCsrfToken() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/activate", USER_ID).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(AdminUserController.SUCCESS_ATTRIBUTE,
                        AdminUserController.USER_ACTIVATED_MESSAGE));

        verify(userService).activate(USER_ID);

    }

    @Test
    void resetPassword_shouldResetPasswordAndRedirectToList_whenRequestHasCsrfToken() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/reset-password", USER_ID).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(AdminUserController.SUCCESS_ATTRIBUTE,
                        AdminUserController.PASSWORD_RESET_MESSAGE));

        verify(userService).resetPassword(USER_ID, TestCurrentUsers.ID);

    }

    @ParameterizedTest
    @ValueSource(strings = {"deactivate", "activate", "reset-password"})
    void changeStatus_shouldReturnForbidden_whenCsrfTokenIsMissing(String action) throws Exception {

        mockMvc.perform(post("/admin/users/{id}/{action}", USER_ID, action))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"deactivate", "activate", "reset-password"})
    @WithCurrentUser(roles = "STAFF")
    void changeStatus_shouldReturnForbidden_whenUserIsStaff(String action) throws Exception {

        mockMvc.perform(post("/admin/users/{id}/{action}", USER_ID, action).with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userService);

    }

    private MockHttpServletRequestBuilder newUserRequest(Map<String, String> changedFields) {

        Map<String, String> fields = new HashMap<>(Map.of(
                "firstName", newUserForm.getFirstName(),
                "lastName", newUserForm.getLastName(),
                "email", newUserForm.getEmail(),
                "role", newUserForm.getRole().name()));
        fields.putAll(changedFields);

        MockHttpServletRequestBuilder request = post("/admin/users/new").with(csrf());
        fields.forEach(request::param);

        return request;

    }

    private MockHttpServletRequestBuilder editRequest(Map<String, String> changedFields) {

        Map<String, String> fields = new HashMap<>(Map.of(
                "firstName", userDataForm.getFirstName(),
                "lastName", userDataForm.getLastName(),
                "email", userDataForm.getEmail()));
        fields.putAll(changedFields);

        MockHttpServletRequestBuilder request = post("/admin/users/{id}/edit", USER_ID).with(csrf());
        fields.forEach(request::param);

        return request;

    }

    private static NewUserForm newUserForm() {

        NewUserForm form = new NewUserForm();
        form.setFirstName("Anna");
        form.setLastName("Kovalenko");
        form.setEmail("anna.kovalenko@university.example");
        form.setRole(RoleName.STAFF);

        return form;

    }

    private static UserDataForm userDataForm() {

        UserDataForm form = new UserDataForm();
        form.setFirstName("Ivan");
        form.setLastName("Petrenko");
        form.setEmail("ivan.petrenko.new@university.example");

        return form;

    }

}
