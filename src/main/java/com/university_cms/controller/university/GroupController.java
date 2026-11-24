package com.university_cms.controller.university;

import com.university_cms.service.university.GroupService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.IOException;

/**
 * Groups: every logged-in user reads the list and the page of a group.
 * The rules of access are in SecurityConfig.
 */
@Controller
@RequestMapping("/groups")
public class GroupController {

    public static final String LIST_VIEW        = "groups/list";
    public static final String DETAILS_VIEW     = "groups/details";
    public static final String GROUPS_ATTRIBUTE = "groups";
    public static final String GROUP_ATTRIBUTE  = "group";

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(GROUPS_ATTRIBUTE, groupService.findAllRows());
        return LIST_VIEW;
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute(GROUP_ATTRIBUTE, groupService.findDetails(id));
        return DETAILS_VIEW;
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception, HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

}
