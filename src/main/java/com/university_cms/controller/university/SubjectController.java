package com.university_cms.controller.university;

import com.university_cms.service.university.SubjectService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/subjects")
public class SubjectController {

    public static final String LIST_VIEW = "subjects/list";
    public static final String SUBJECTS_ATTRIBUTE = "subjects";

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(SUBJECTS_ATTRIBUTE, subjectService.findAllRows());
        return LIST_VIEW;
    }

}
