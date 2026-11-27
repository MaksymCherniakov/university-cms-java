package com.university_cms.controller.user;

import com.university_cms.exception.user.RoleChangeNotAllowedException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.user.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin panel: the list of users and adding and removing roles. Only ADMIN and OWNER open it, see SecurityConfig.
 * The rules of changing roles are checked by UserService; the controller only shows the message of a refusal.
 */
@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    public static final String LIST_VIEW                    = "admin/users";
    public static final String USERS_ATTRIBUTE              = "users";
    public static final String ASSIGNABLE_ROLES_ATTRIBUTE   = "assignableRoles";
    public static final String ERROR_ATTRIBUTE              = "errorMessage";

    private static final String REDIRECT_TO_LIST = "redirect:/admin/users";

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {

        model.addAttribute(USERS_ATTRIBUTE, userService.findAllRows());
        model.addAttribute(ASSIGNABLE_ROLES_ATTRIBUTE, UserService.ASSIGNABLE_ROLES);

        return LIST_VIEW;

    }

    @PostMapping("/{id}/roles/{role}")
    public String addRole(@PathVariable Long id,
                          @PathVariable RoleName role) {

        userService.addRole(id, role);

        return REDIRECT_TO_LIST;

    }

    @PostMapping("/{id}/roles/{role}/remove")
    public String removeRole(@PathVariable Long id,
                             @PathVariable RoleName role) {

        userService.removeRole(id, role);

        return REDIRECT_TO_LIST;

    }

    @ExceptionHandler(RoleChangeNotAllowedException.class)
    public String handleRoleChangeNotAllowed(RoleChangeNotAllowedException exception,
                                             RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());

        return REDIRECT_TO_LIST;

    }

}
