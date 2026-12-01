package com.university_cms.controller.schedule;

import com.university_cms.config.security.CanViewMySchedule;
import com.university_cms.dto.view.schedule.ScheduleDay;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.schedule.ScheduleService;
import com.university_cms.service.schedule.ScheduleView;
import com.university_cms.service.user.CurrentUser;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Controller
public class MyScheduleController {

    public static final String MY_SCHEDULE_VIEW     = "schedule/my-schedule";
    public static final String DAYS_ATTRIBUTE       = "days";
    public static final String DATE_ATTRIBUTE       = "date";
    public static final String VIEW_ATTRIBUTE       = "view";
    public static final String VIEWS_ATTRIBUTE      = "views";
    public static final String TEACHER_ATTRIBUTE    = "teacherSchedule";
    public static final String NO_GROUP_ATTRIBUTE   = "noGroup";
    public static final String NO_PROFILE_ATTRIBUTE = "noProfile";

    public static final String DATE_PARAMETER = "date";
    public static final String VIEW_PARAMETER = "view";

    private static final String DEFAULT_VIEW = "day";

    private final ScheduleService scheduleService;

    public MyScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @CanViewMySchedule
    @GetMapping("/my-schedule")
    public String mySchedule(@RequestParam(name = DATE_PARAMETER, required = false)
                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                             Model model,
                             @AuthenticationPrincipal CurrentUser currentUser) {

        LocalDate chosenDate = date == null ? LocalDate.now(ZoneId.systemDefault()) : date;
        boolean   teacher    = currentUser.hasRole(RoleName.TEACHER);

        Optional<List<ScheduleDay>> days = teacher
                ? scheduleService.findTeacherSchedule(currentUser.getId(), chosenDate, view)
                : scheduleService.findStudentSchedule(currentUser.getId(), chosenDate, view);

        model.addAttribute(DATE_ATTRIBUTE, chosenDate);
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

}
