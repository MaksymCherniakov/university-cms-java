package com.university_cms.controller.schedule;

import com.university_cms.service.schedule.TimeSlotService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/time-slots")
public class TimeSlotController {

    public static final String LIST_VIEW = "time-slots/list";
    public static final String TIME_SLOTS_ATTRIBUTE = "timeSlots";

    private final TimeSlotService timeSlotService;

    public TimeSlotController(TimeSlotService timeSlotService) {
        this.timeSlotService = timeSlotService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(TIME_SLOTS_ATTRIBUTE, timeSlotService.findAllRows());
        return LIST_VIEW;
    }

}
