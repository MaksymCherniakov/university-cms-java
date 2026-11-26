package com.university_cms.controller.university;

import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.StudentService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;

/**
 * Students: STAFF, ADMIN and OWNER see the list (the rules of access are in SecurityConfig).
 * <p>
 * The list is shown by pages and can be filtered by group: "?group=all" (the default), "?group=none" (students without
 * a group) or "?group={id}". The filter goes back to the page ("groupFilter"), so the links to the other pages keep it.
 */
@Controller
@RequestMapping("/students")
public class StudentController {

    public static final String LIST_VIEW              = "students/list";
    public static final String STUDENT_PAGE_ATTRIBUTE = "studentPage";
    public static final String GROUPS_ATTRIBUTE       = "groups";
    public static final String GROUP_FILTER_ATTRIBUTE = "groupFilter";

    private final StudentService studentService;
    private final GroupService   groupService;

    public StudentController(StudentService studentService, GroupService groupService) {
        this.studentService = studentService;
        this.groupService   = groupService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = StudentService.ALL_GROUPS) String group,
                       @RequestParam(defaultValue = "0") int page, Model model) {

        model.addAttribute(STUDENT_PAGE_ATTRIBUTE, studentService.findPage(group, page));
        model.addAttribute(GROUPS_ATTRIBUTE, groupService.findAllOptions());
        model.addAttribute(GROUP_FILTER_ATTRIBUTE, group);

        return LIST_VIEW;

    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception, HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

}
