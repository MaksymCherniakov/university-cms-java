package com.university_cms.controller.university;

import com.university_cms.service.university.TeacherService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.IOException;

@Controller
@RequestMapping("/teachers")
public class TeacherController {

    public static final String LIST_VIEW          = "teachers/list";
    public static final String DETAILS_VIEW       = "teachers/details";
    public static final String TEACHERS_ATTRIBUTE = "teachers";
    public static final String TEACHER_ATTRIBUTE  = "teacher";

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(TEACHERS_ATTRIBUTE, teacherService.findAllRows());
        return LIST_VIEW;
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id,
                          Model model) {
        model.addAttribute(TEACHER_ATTRIBUTE, teacherService.findWithSubjects(id));
        return DETAILS_VIEW;
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception,
                               HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

}
