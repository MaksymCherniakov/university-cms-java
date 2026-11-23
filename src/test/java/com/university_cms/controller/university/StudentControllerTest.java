package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.service.university.StudentService;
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

@WebMvcTest(StudentController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class StudentControllerTest {

    private static final StudentRow SHEVCHENKO = new StudentRow(1L, "Olena", "Shevchenko", "olena.shevchenko@example.com", "FIT", "107", true);
    private static final StudentRow BONDAR = new StudentRow(2L, "Petro", "Bondar", "petro.bondar@example.com", null, null, true);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @Test
    void list_shouldReturnListViewWithStudents_whenStudentsExist() throws Exception {

        when(studentService.findAllRows()).thenReturn(List.of(BONDAR, SHEVCHENKO));

        mockMvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(view().name(StudentController.LIST_VIEW))
                .andExpect(model().attribute(StudentController.STUDENTS_ATTRIBUTE, List.of(BONDAR, SHEVCHENKO)));

    }

}
