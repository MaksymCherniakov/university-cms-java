package com.university_cms.service.schedule;

import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.dto.view.schedule.ScheduleDay;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.university.Student;
import com.university_cms.model.university.Teacher;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.repository.university.TeacherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ScheduleService {

    private final LessonRepository  lessonRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;

    public ScheduleService(LessonRepository lessonRepository, StudentRepository studentRepository,
                           TeacherRepository teacherRepository) {

        this.lessonRepository  = lessonRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;

    }

    public Optional<List<ScheduleDay>> findStudentSchedule(Long userId, LocalDate date, ScheduleView view) {

        Optional<Student> student = studentRepository.findWithGroupByUserId(userId);

        if (student.isEmpty() || student.get().getGroup() == null) {
            return Optional.empty();
        }

        SchedulePeriod period = SchedulePeriod.of(date, view);

        return Optional.of(toDays(lessonRepository.findAllByGroupIdInPeriod(student.get().getGroup().getId(),
                period.firstDay(), period.lastDay())));

    }

    public Optional<List<ScheduleDay>> findTeacherSchedule(Long userId, LocalDate date, ScheduleView view) {

        Optional<Teacher> teacher = teacherRepository.findByUserId(userId);

        if (teacher.isEmpty()) {
            return Optional.empty();
        }

        SchedulePeriod period = SchedulePeriod.of(date, view);

        return Optional.of(toDays(lessonRepository.findAllByTeacherIdInPeriod(teacher.get().getId(),
                period.firstDay(), period.lastDay())));

    }

    private static List<ScheduleDay> toDays(List<Lesson> lessons) {

        Map<LocalDate, List<LessonRow>> rowsByDate = new LinkedHashMap<>();

        for (Lesson lesson : lessons) {

            List<LessonRow> dayRows = rowsByDate.get(lesson.getDate());

            if (dayRows == null) {

                dayRows = new ArrayList<>();

                rowsByDate.put(lesson.getDate(), dayRows);

            }

            dayRows.add(LessonService.toRow(lesson));

        }

        List<ScheduleDay> days = new ArrayList<>();

        rowsByDate.forEach((date, rows) -> days.add(new ScheduleDay(date, List.copyOf(rows))));

        return days;

    }

}
