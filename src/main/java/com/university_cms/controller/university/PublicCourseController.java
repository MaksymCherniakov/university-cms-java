package com.university_cms.controller.university;

import com.university_cms.service.university.SubjectService;
import com.university_cms.service.user.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PublicCourseController {

    public static final String LIST_VIEW          = "courses/list";
    public static final String COURSES_ATTRIBUTE  = "courses";

    private static final String REDIRECT_TO_SUBJECTS = "redirect:/subjects";

    private final SubjectService subjectService;

    public PublicCourseController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping("/courses")
    public String list(@AuthenticationPrincipal CurrentUser currentUser, Model model) {

        if (currentUser != null) {
            return REDIRECT_TO_SUBJECTS;
        }

        model.addAttribute(COURSES_ATTRIBUTE, subjectService.findAllPublicCourses());

        return LIST_VIEW;

    }

}
