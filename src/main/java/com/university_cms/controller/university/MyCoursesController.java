package com.university_cms.controller.university;

import com.university_cms.config.security.CanViewMyCourses;
import com.university_cms.service.university.TeacherService;
import com.university_cms.service.user.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MyCoursesController {

    public static final String MY_COURSES_VIEW      = "teachers/my-courses";
    public static final String COURSES_ATTRIBUTE    = "courses";
    public static final String NO_PROFILE_ATTRIBUTE = "noProfile";

    private final TeacherService teacherService;

    public MyCoursesController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @CanViewMyCourses
    @GetMapping("/my-courses")
    public String myCourses(Model model,
                            @AuthenticationPrincipal CurrentUser currentUser) {

        teacherService.findOwnSubjects(currentUser.getId())
                .ifPresentOrElse(courses -> model.addAttribute(COURSES_ATTRIBUTE, courses),
                        () -> model.addAttribute(NO_PROFILE_ATTRIBUTE, true));

        return MY_COURSES_VIEW;

    }

}
