package com.university_cms.controller;

import com.university_cms.model.enums.RoleName;
import com.university_cms.service.university.StudentService;
import com.university_cms.service.user.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The home page. A student also sees their own group on it: the page shows the group ("ownGroup") with a link to the
 * page of the group, or a message when the student is not in a group yet. The group is read only for a student.
 * An anonymous user gets the welcome page on the same path.
 */
@Controller
public class HomeController {

    public static final String HOME_VIEW           = "index";
    public static final String WELCOME_VIEW        = "welcome";
    public static final String OWN_GROUP_ATTRIBUTE = "ownGroup";

    private final StudentService studentService;

    public HomeController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/")
    public String home(Model model,
                       @AuthenticationPrincipal CurrentUser currentUser) {

        if (currentUser == null) {
            return WELCOME_VIEW;
        }

        if (currentUser.hasRole(RoleName.STUDENT)) {
            studentService.findOwnGroup(currentUser.getId())
                    .ifPresent(group -> model.addAttribute(OWN_GROUP_ATTRIBUTE, group));
        }

        return HOME_VIEW;

    }

}
