package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.service.university.GroupService;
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

@WebMvcTest(GroupController.class)
@Import(SecurityConfig.class)
class GroupControllerTest {

    private static final String USERNAME = "test";
    private static final String STUDENT  = "STUDENT";

    private static final String LOGIN_URL = "/login";
    private static final String LIST_URL  = "/groups";

    private static final GroupRow FIT_107 =
            new GroupRow(1L, "FIT", "107", "Faculty of Information Technology", 25L);
    private static final GroupRow ECO_201 =
            new GroupRow(2L, "ECO", "201", "Faculty of Economics", 0L);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    // List (US-59)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void list_shouldReturnListViewWithGroups_whenUserHasAnyRole(String role) throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(ECO_201, FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attribute(GroupController.GROUPS_ATTRIBUTE, List.of(ECO_201, FIT_107)));

    }

    /** A group is shown as "short faculty name-group name" (rule 14), a group without students with 0. */
    @Test
    void list_shouldShowGroupsWithFacultyShortName_whenGroupsExist() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(ECO_201, FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString("ECO-201")))
                .andExpect(content().string(containsString("FIT-107")))
                .andExpect(content().string(containsString("Faculty of Information Technology")));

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
    void list_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(LIST_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    private static RequestPostProcessor loggedIn(String role) {
        return user(USERNAME).roles(role);
    }

}
