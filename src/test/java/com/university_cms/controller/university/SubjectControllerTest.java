package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.service.university.SubjectService;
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

@WebMvcTest(SubjectController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class SubjectControllerTest {

    private static final SubjectRow DATABASES =
            new SubjectRow(1L, "DB-101", "Databases", "Software Engineering");
    private static final SubjectRow ACCOUNTING =
            new SubjectRow(2L, "ACC-201", "Accounting", "Finance");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SubjectService subjectService;

    @Test
    void list_shouldReturnListViewWithSubjects_whenSubjectsExist() throws Exception {

        when(subjectService.findAllRows()).thenReturn(List.of(ACCOUNTING, DATABASES));

        mockMvc.perform(get("/subjects"))
                .andExpect(status().isOk())
                .andExpect(view().name(SubjectController.LIST_VIEW))
                .andExpect(model().attribute(SubjectController.SUBJECTS_ATTRIBUTE,
                        List.of(ACCOUNTING, DATABASES)));

    }

}
