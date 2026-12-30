package com.university_cms.controller.user;

import com.university_cms.service.user.CurrentUser;
import com.university_cms.service.user.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ProfileController {

    public static final String PROFILE_VIEW        = "profile";
    public static final String PROFILE_ATTRIBUTE   = "profile";

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal CurrentUser currentUser, Model model) {

        model.addAttribute(PROFILE_ATTRIBUTE, userService.findProfile(currentUser.getId()));

        return PROFILE_VIEW;

    }

}
