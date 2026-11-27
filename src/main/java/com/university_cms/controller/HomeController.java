package com.university_cms.controller;

import com.university_cms.model.enums.RoleName;
import com.university_cms.service.university.StudentService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The home page. A student also sees their own group on it: the page shows the group ("ownGroup") with a link to the
 * page of the group, or a message when the student is not in a group yet. The group is read only for a student.
 */
@Controller
public class HomeController {

    public static final String HOME_VIEW           = "index";
    public static final String OWN_GROUP_ATTRIBUTE = "ownGroup";

    private static final String STUDENT_AUTHORITY = "ROLE_" + RoleName.STUDENT;

    private final StudentService studentService;

    public HomeController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/")
    public String home(Model model,
                       Authentication authentication) {

        if (isStudent(authentication)) {
            studentService.findOwnGroup(authentication.getName())
                    .ifPresent(group -> model.addAttribute(OWN_GROUP_ATTRIBUTE, group));
        }

        return HOME_VIEW;

    }

    private static boolean isStudent(Authentication authentication) {

        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (STUDENT_AUTHORITY.equals(authority.getAuthority())) {
                return true;
            }
        }

        return false;

    }

}
