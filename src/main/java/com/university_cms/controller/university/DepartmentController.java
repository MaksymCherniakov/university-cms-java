package com.university_cms.controller.university;

import com.university_cms.service.university.DepartmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/departments")
public class DepartmentController {

    public static final String LIST_VIEW = "departments/list";
    public static final String DEPARTMENTS_ATTRIBUTE = "departments";

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(DEPARTMENTS_ATTRIBUTE, departmentService.findAllRows());
        return LIST_VIEW;
    }

}
