package com.university_cms.controller.university;

import com.university_cms.service.university.FacultyService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/faculties")
public class FacultyController {

    public static final String LIST_VIEW = "faculties/list";
    public static final String FACULTIES_ATTRIBUTE = "faculties";

    private final FacultyService facultyService;

    public FacultyController(FacultyService facultyService) {
        this.facultyService = facultyService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(FACULTIES_ATTRIBUTE, facultyService.findAllRows());
        return LIST_VIEW;
    }

}
