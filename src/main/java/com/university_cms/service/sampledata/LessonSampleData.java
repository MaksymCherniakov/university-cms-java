package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.LessonData;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.schedule.TimeSlotRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Creates the lessons of sample-data.json for several weeks around the current one, so the view of a month has
 * lessons: a lesson gives the day of the week, and it is repeated in every week from WEEKS_BEFORE weeks before the
 * current week to WEEKS_AFTER weeks after it. The "cancelled" mark of the file is for the current week only, the lessons
 * of the other weeks are not cancelled. A lesson refers to its subject by the code, to the teacher by the last name,
 * to the room by its name, to the pair by its number and to the groups as "FIT-107".
 * The pairs come from the pair grid of the Flyway migration V4.
 */
@Component
@Profile("create-sample-data")
public class LessonSampleData {

    private static final int WEEKS_BEFORE = 2;
    private static final int WEEKS_AFTER  = 4;

    private final TimeSlotRepository timeSlotRepository;
    private final LessonRepository   lessonRepository;

    public LessonSampleData(TimeSlotRepository timeSlotRepository, LessonRepository lessonRepository) {
        this.timeSlotRepository = timeSlotRepository;
        this.lessonRepository   = lessonRepository;
    }

    public List<Lesson> create(LocalDate today, List<LessonData> lessonDataList, List<Group> groupList,
                               List<Room> roomList, List<Teacher> teacherList, List<Subject> subjectList) {

        Map<Integer, TimeSlot> pairs = timeSlotRepository.findAllOrderedByPairNumber().stream()
                .collect(Collectors.toMap(TimeSlot::getPairNumber, timeSlot -> timeSlot));

        Map<String, Subject> subjects = subjectList.stream()
                .collect(Collectors.toMap(Subject::getCode, subject -> subject));

        Map<String, Teacher> teachers = teacherList.stream()
                .collect(Collectors.toMap(teacher -> teacher.getUser().getLastName(), teacher -> teacher));

        Map<String, Room> rooms = roomList.stream()
                .collect(Collectors.toMap(Room::getName, room -> room));

        Map<String, Group> groups = groupList.stream()
                .collect(Collectors.toMap(
                        group -> group.getFaculty().getShortName() + "-" + group.getName(),
                        group -> group));

        List<Lesson> lessons = new ArrayList<>();

        for (int weekOffset = -WEEKS_BEFORE; weekOffset <= WEEKS_AFTER; weekOffset++) {

            for (LessonData lessonData : lessonDataList) {

                Set<Group> lessonGroups = new HashSet<>();
                for (String groupName : lessonData.groups()) {
                    lessonGroups.add(Objects.requireNonNull(groups.get(groupName),
                            "sample-data.json: no group " + groupName));
                }

                TimeSlot timeSlot = Objects.requireNonNull(pairs.get(lessonData.pair()),
                        "sample-data.json: no pair " + lessonData.pair());
                Subject  subject  = Objects.requireNonNull(subjects.get(lessonData.subject()),
                        "sample-data.json: no subject " + lessonData.subject());
                Teacher  teacher  = Objects.requireNonNull(teachers.get(lessonData.teacher()),
                        "sample-data.json: no teacher " + lessonData.teacher());
                Room     room     = Objects.requireNonNull(rooms.get(lessonData.room()),
                        "sample-data.json: no room " + lessonData.room());

                LocalDate date = today.with(lessonData.day()).plusWeeks(weekOffset);

                Lesson lesson = new Lesson(subject, teacher, room, timeSlot, date, lessonData.type(), lessonGroups);
                lesson.setCancelled(lessonData.cancelled() && weekOffset == 0);
                lessons.add(lesson);

            }

        }

        lessonRepository.saveAll(lessons);

        return lessons;

    }

}
