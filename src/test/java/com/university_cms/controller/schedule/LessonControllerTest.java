package com.university_cms.controller.schedule;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.model.enums.LessonType;
import com.university_cms.service.schedule.LessonService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(LessonController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STUDENT")
class LessonControllerTest {

    private static final LessonRow DATABASES_LECTURE = new LessonRow(1L, LocalDate.of(2026, 12, 1), 1,
            LocalTime.of(8, 30), LocalTime.of(10, 0), "Databases", LessonType.LECTURE, "Ivan", "Petrenko",
            "Main", "301", false, List.of("FIT-107", "FIT-108"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LessonService lessonService;

    @Test
    void list_shouldReturnListViewWithLessons_whenLessonsExist() throws Exception {

        when(lessonService.findAllRows()).thenReturn(List.of(DATABASES_LECTURE));

        mockMvc.perform(get("/lessons"))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.LESSONS_ATTRIBUTE, List.of(DATABASES_LECTURE)));

    }

}
