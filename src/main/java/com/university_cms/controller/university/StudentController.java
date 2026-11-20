package com.university_cms.controller.university;

import com.university_cms.service.university.StudentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/students")
public class StudentController {

    public static final String LIST_VIEW = "students/list";
    public static final String STUDENTS_ATTRIBUTE = "students";

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(STUDENTS_ATTRIBUTE, studentService.findAllRows());
        return LIST_VIEW;
    }

}
