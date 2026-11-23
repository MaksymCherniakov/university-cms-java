package com.university_cms.controller.schedule;

import com.university_cms.service.schedule.LessonService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/lessons")
public class LessonController {

    public static final String LIST_VIEW = "lessons/list";
    public static final String LESSONS_ATTRIBUTE = "lessons";

    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(LESSONS_ATTRIBUTE, lessonService.findAllRows());
        return LIST_VIEW;
    }

}
