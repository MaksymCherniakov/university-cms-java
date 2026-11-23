package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.service.university.GroupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(GroupController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class GroupControllerTest {

    private static final GroupRow FIT_107 =
            new GroupRow(1L, "FIT", "107", "Faculty of Information Technology", 25L);
    private static final GroupRow ECO_201 =
            new GroupRow(2L, "ECO", "201", "Faculty of Economics", 0L);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    @Test
    void list_shouldReturnListViewWithGroups_whenGroupsExist() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(ECO_201, FIT_107));

        mockMvc.perform(get("/groups"))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attribute(GroupController.GROUPS_ATTRIBUTE, List.of(ECO_201, FIT_107)));

    }

}
