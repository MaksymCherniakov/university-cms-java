package com.university_cms.controller.university;

import com.university_cms.service.university.GroupService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/groups")
public class GroupController {

    public static final String LIST_VIEW = "groups/list";
    public static final String GROUPS_ATTRIBUTE = "groups";

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(GROUPS_ATTRIBUTE, groupService.findAllRows());
        return LIST_VIEW;
    }

}
