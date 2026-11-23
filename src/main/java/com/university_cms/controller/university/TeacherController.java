package com.university_cms.controller.university;

import com.university_cms.service.university.TeacherService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/teachers")
public class TeacherController {

    public static final String LIST_VIEW = "teachers/list";
    public static final String TEACHERS_ATTRIBUTE = "teachers";

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(TEACHERS_ATTRIBUTE, teacherService.findAllRows());
        return LIST_VIEW;
    }

}
