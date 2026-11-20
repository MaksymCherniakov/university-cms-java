package com.university_cms.controller.schedule;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.schedule.RoomRow;
import com.university_cms.service.schedule.RoomService;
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

@WebMvcTest(RoomController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class RoomControllerTest {

    private static final RoomRow MAIN_301    = new RoomRow(1L, "Main", "301", 40);
    private static final RoomRow LIBRARY_12  = new RoomRow(2L, "Library", "12", 20);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RoomService roomService;

    @Test
    void list_shouldReturnListViewWithRooms_whenRoomsExist() throws Exception {

        when(roomService.findAllRows()).thenReturn(List.of(LIBRARY_12, MAIN_301));

        mockMvc.perform(get("/rooms"))
                .andExpect(status().isOk())
                .andExpect(view().name(RoomController.LIST_VIEW))
                .andExpect(model().attribute(RoomController.ROOMS_ATTRIBUTE, List.of(LIBRARY_12, MAIN_301)));

    }

}
