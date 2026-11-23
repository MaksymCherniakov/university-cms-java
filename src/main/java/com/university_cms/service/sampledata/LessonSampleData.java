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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Creates the lessons of sample-data.json in the current week: a lesson gives the day of the week, and the date is
 * that day of the week of the given day. A lesson refers to its subject by the code, to the teacher by the last name,
 * to the room by its name, to the pair by its number and to the groups as "FIT-107".
 * The pairs come from the pair grid of the Flyway migration V4.
 */
@Component
@Profile("create-sample-data")
public class LessonSampleData {

    private final TimeSlotRepository timeSlotRepository;
    private final LessonRepository   lessonRepository;

    public LessonSampleData(TimeSlotRepository timeSlotRepository, LessonRepository lessonRepository) {
        this.timeSlotRepository = timeSlotRepository;
        this.lessonRepository   = lessonRepository;
    }

    public List<Lesson> create(LocalDate today, List<LessonData> lessonDataList, List<Group> groupList,
                               List<Room> roomList, List<Teacher> teacherList, List<Subject> subjectList) {

        // Maps "name -> record", so a lesson can take its records by the names written in the JSON file.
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

        List<Lesson> lessons = lessonDataList.stream()
                .map(lessonData -> {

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

                    Lesson lesson = new Lesson(subject, teacher, room, timeSlot, today.with(lessonData.day()),
                            lessonData.type(), lessonGroups);
                    lesson.setCancelled(lessonData.cancelled());
                    return lesson;

                })
                .toList();

        lessonRepository.saveAll(lessons);

        return lessons;

    }

}
