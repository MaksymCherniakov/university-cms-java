package com.university_cms.controller.user;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.user.UserRow;
import com.university_cms.exception.user.RoleChangeNotAllowedException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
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
@WithMockUser(roles = "ADMIN")
class AdminUserControllerTest {

    private static final Long USER_ID = 7L;

    private static final UserRow IVAN = new UserRow(USER_ID, "ivan.petrenko@university.example", "Ivan Petrenko",
            true, List.of(RoleName.STUDENT), false);
    private static final UserRow OWNER = new UserRow(1L, "owner@university.example", "Main Owner",
            true, List.of(RoleName.OWNER), true);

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
    @WithMockUser(roles = "STAFF")
    void addRole_shouldReturnForbidden_whenUserIsStaff() throws Exception {

        mockMvc.perform(post("/admin/users/{id}/roles/{role}", USER_ID, "ADMIN").with(csrf()))
                .andExpect(status().isForbidden());

    }

}
