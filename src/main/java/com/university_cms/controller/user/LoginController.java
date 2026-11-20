package com.university_cms.controller.user;

import com.university_cms.service.user.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Shows the login page. The form is processed by Spring Security (POST /login), see SecurityConfig.
 */
@Controller
public class LoginController {

    public static final String LOGIN_VIEW = "login";
    public static final String USER_EMAILS_ATTRIBUTE = "userEmails";

    private final UserService userService;

    public LoginController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute(USER_EMAILS_ATTRIBUTE, userService.findAllEmails());
        return LOGIN_VIEW;
    }

}
