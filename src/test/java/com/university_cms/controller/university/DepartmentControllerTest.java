package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.DepartmentRow;
import com.university_cms.service.university.DepartmentService;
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

@WebMvcTest(DepartmentController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class DepartmentControllerTest {

    private static final DepartmentRow SOFTWARE_ENGINEERING =
            new DepartmentRow(1L, "Software Engineering", "Faculty of Information Technology");
    private static final DepartmentRow FINANCE =
            new DepartmentRow(2L, "Finance", "Faculty of Economics");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DepartmentService departmentService;

    @Test
    void list_shouldReturnListViewWithDepartments_whenDepartmentsExist() throws Exception {

        when(departmentService.findAllRows()).thenReturn(List.of(FINANCE, SOFTWARE_ENGINEERING));

        mockMvc.perform(get("/departments"))
                .andExpect(status().isOk())
                .andExpect(view().name(DepartmentController.LIST_VIEW))
                .andExpect(model().attribute(DepartmentController.DEPARTMENTS_ATTRIBUTE,
                        List.of(FINANCE, SOFTWARE_ENGINEERING)));

    }

}
