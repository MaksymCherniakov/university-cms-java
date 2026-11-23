package com.university_cms.controller.schedule;

import com.university_cms.service.schedule.RoomService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/rooms")
public class RoomController {

    public static final String LIST_VIEW = "rooms/list";
    public static final String ROOMS_ATTRIBUTE = "rooms";

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(ROOMS_ATTRIBUTE, roomService.findAllRows());
        return LIST_VIEW;
    }

}
