package com.university_cms.controller.schedule;

import com.university_cms.config.security.CanViewMySchedule;
import com.university_cms.controller.enums.message.LessonMessage;
import com.university_cms.dto.view.schedule.ScheduleDay;
import com.university_cms.exception.schedule.LessonConflictException;
import com.university_cms.exception.schedule.LessonInPastException;
import com.university_cms.exception.schedule.LessonNotOwnedException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.schedule.LessonService;
import com.university_cms.service.schedule.ScheduleService;
import com.university_cms.service.schedule.ScheduleView;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.user.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Controller
public class MyScheduleController {

    public static final String MY_SCHEDULE_VIEW            = "schedule/my-schedule";
    public static final String DAYS_ATTRIBUTE              = "days";
    public static final String DATE_ATTRIBUTE              = "date";
    public static final String TODAY_ATTRIBUTE             = "today";
    public static final String VIEW_ATTRIBUTE              = "view";
    public static final String VIEWS_ATTRIBUTE             = "views";
    public static final String TEACHER_ATTRIBUTE           = "teacherSchedule";
    public static final String NO_GROUP_ATTRIBUTE          = "noGroup";
    public static final String NO_PROFILE_ATTRIBUTE        = "noProfile";
    public static final String RESTORE_CONFLICTS_ATTRIBUTE = "restoreConflicts";
    public static final String SUCCESS_ATTRIBUTE           = "successMessageKey";
    public static final String ERROR_ATTRIBUTE             = "errorMessageKey";

    public static final String DATE_PARAMETER = "date";
    public static final String VIEW_PARAMETER = "view";

    private static final String DEFAULT_VIEW         = "day";
    private static final String REDIRECT_TO_SCHEDULE = "redirect:/my-schedule";

    private final ScheduleService scheduleService;
    private final LessonService   lessonService;
    private final CurrentDate     currentDate;

    public MyScheduleController(ScheduleService scheduleService, LessonService lessonService,
                                CurrentDate currentDate) {
        this.scheduleService = scheduleService;
        this.lessonService   = lessonService;
        this.currentDate     = currentDate;
    }

    @CanViewMySchedule
    @GetMapping("/my-schedule")
    public String mySchedule(@RequestParam(name = DATE_PARAMETER, required = false)
                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                             Model model,
                             @AuthenticationPrincipal CurrentUser currentUser) {

        return scheduleView(dateOrToday(date), view, model, currentUser);

    }

    @PostMapping("/my-schedule/lessons/{id}/cancel")
    public String cancel(@PathVariable Long id,
                         @RequestParam(name = DATE_PARAMETER, required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                         RedirectAttributes redirectAttributes,
                         @AuthenticationPrincipal CurrentUser currentUser) {

        try {
            lessonService.cancelOwn(id, currentUser);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, LessonMessage.CANCELLED.getKey());
        } catch (LessonInPastException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey());
        } catch (LessonNotOwnedException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, LessonMessage.NOT_OWN.getKey());
        }

        return redirectToSchedule(dateOrToday(date), view, redirectAttributes);

    }

    @PostMapping("/my-schedule/lessons/{id}/restore")
    public String restore(@PathVariable Long id,
                          @RequestParam(name = DATE_PARAMETER, required = false)
                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                          Model model,
                          RedirectAttributes redirectAttributes,
                          @AuthenticationPrincipal CurrentUser currentUser) {

        try {
            lessonService.restoreOwn(id, currentUser);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, LessonMessage.RESTORED.getKey());
        } catch (LessonInPastException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey());
        } catch (LessonNotOwnedException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, LessonMessage.NOT_OWN.getKey());
        } catch (LessonConflictException exception) {
            model.addAttribute(RESTORE_CONFLICTS_ATTRIBUTE, exception.getConflicts());
            return scheduleView(dateOrToday(date), view, model, currentUser);
        }

        return redirectToSchedule(dateOrToday(date), view, redirectAttributes);

    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception,
                               HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

    private String scheduleView(LocalDate date, ScheduleView view, Model model, CurrentUser currentUser) {

        boolean teacher = currentUser.hasRole(RoleName.TEACHER);

        Optional<List<ScheduleDay>> days = teacher
                ? scheduleService.findTeacherSchedule(currentUser.getId(), date, view)
                : scheduleService.findStudentSchedule(currentUser.getId(), date, view);

        model.addAttribute(DATE_ATTRIBUTE, date);
        model.addAttribute(TODAY_ATTRIBUTE, currentDate.today());
        model.addAttribute(VIEW_ATTRIBUTE, view);
        model.addAttribute(VIEWS_ATTRIBUTE, ScheduleView.values());
        model.addAttribute(TEACHER_ATTRIBUTE, teacher);

        if (days.isPresent()) {
            model.addAttribute(DAYS_ATTRIBUTE, days.get());
        } else if (teacher) {
            model.addAttribute(NO_PROFILE_ATTRIBUTE, true);
        } else {
            model.addAttribute(NO_GROUP_ATTRIBUTE, true);
        }

        return MY_SCHEDULE_VIEW;

    }

    private LocalDate dateOrToday(LocalDate date) {
        return date == null ? currentDate.today() : date;
    }

    private static String redirectToSchedule(LocalDate date, ScheduleView view, RedirectAttributes redirectAttributes) {

        redirectAttributes.addAttribute(DATE_PARAMETER, date.toString());
        redirectAttributes.addAttribute(VIEW_PARAMETER, view.name().toLowerCase(Locale.ROOT));

        return REDIRECT_TO_SCHEDULE;

    }

}
