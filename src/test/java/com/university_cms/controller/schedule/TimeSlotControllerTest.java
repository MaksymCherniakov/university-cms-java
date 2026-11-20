package com.university_cms.controller.schedule;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.schedule.TimeSlotRow;
import com.university_cms.service.schedule.TimeSlotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(TimeSlotController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class TimeSlotControllerTest {

    private static final TimeSlotRow FIRST_PAIR = new TimeSlotRow(1L, 1, LocalTime.of(8, 30), LocalTime.of(10, 0), 15);
    private static final TimeSlotRow SECOND_PAIR = new TimeSlotRow(2L, 2, LocalTime.of(10, 15), LocalTime.of(11, 45), 15);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TimeSlotService timeSlotService;

    @Test
    void list_shouldReturnListViewWithTimeSlots_whenTimeSlotsExist() throws Exception {

        when(timeSlotService.findAllRows()).thenReturn(List.of(FIRST_PAIR, SECOND_PAIR));

        mockMvc.perform(get("/time-slots"))
                .andExpect(status().isOk())
                .andExpect(view().name(TimeSlotController.LIST_VIEW))
                .andExpect(model().attribute(TimeSlotController.TIME_SLOTS_ATTRIBUTE, List.of(FIRST_PAIR, SECOND_PAIR)));

    }

}
