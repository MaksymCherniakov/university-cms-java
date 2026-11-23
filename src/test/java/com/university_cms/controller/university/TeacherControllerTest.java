package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.service.university.TeacherService;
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

@WebMvcTest(TeacherController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class TeacherControllerTest {

    private static final TeacherRow PETRENKO = new TeacherRow(1L, "Ivan", "Petrenko", "ivan.petrenko@example.com", "Software Engineering", true);
    private static final TeacherRow KOVAL = new TeacherRow(2L, "Oksana", "Koval", "oksana.koval@example.com", "Finance", false);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeacherService teacherService;

    @Test
    void list_shouldReturnListViewWithTeachers_whenTeachersExist() throws Exception {

        when(teacherService.findAllRows()).thenReturn(List.of(KOVAL, PETRENKO));

        mockMvc.perform(get("/teachers"))
                .andExpect(status().isOk())
                .andExpect(view().name(TeacherController.LIST_VIEW))
                .andExpect(model().attribute(TeacherController.TEACHERS_ATTRIBUTE, List.of(KOVAL, PETRENKO)));

    }

}
