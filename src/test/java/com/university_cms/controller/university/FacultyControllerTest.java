package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.FacultyRow;
import com.university_cms.service.university.FacultyService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(FacultyController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class FacultyControllerTest {

    private static final FacultyRow FIT = new FacultyRow(1L, "Faculty of Information Technology", "FIT");
    private static final FacultyRow ECO = new FacultyRow(2L, "Faculty of Economics", "ECO");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FacultyService facultyService;

    @Test
    void list_shouldReturnListViewWithFaculties_whenFacultiesExist() throws Exception {

        when(facultyService.findAllRows()).thenReturn(List.of(ECO, FIT));

        mockMvc.perform(get("/faculties"))
                .andExpect(status().isOk())
                .andExpect(view().name(FacultyController.LIST_VIEW))
                .andExpect(model().attribute(FacultyController.FACULTIES_ATTRIBUTE, List.of(ECO, FIT)));

    }

}
