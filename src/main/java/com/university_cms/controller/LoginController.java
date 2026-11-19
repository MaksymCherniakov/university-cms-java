package com.university_cms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Shows the login page. The form is processed by Spring Security (POST /login), see SecurityConfig.
 */
@Controller
public class LoginController {

    public static final String LOGIN_VIEW = "login";

    @GetMapping("/login")
    public String login() {
        return LOGIN_VIEW;
    }

}
