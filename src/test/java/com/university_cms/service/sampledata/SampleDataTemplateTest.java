package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData;
import com.university_cms.dto.sampledata.SampleData.LessonData;
import com.university_cms.dto.view.schedule.LessonConflictKind;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The lessons of sample-data.json are repeated every week, so the lessons of one week must not conflict with each
 * other, or the whole schedule would (rules 1, 2, 3). Cancelled lessons are cancelled in the current week only, so
 * they are checked too.
 */
class SampleDataTemplateTest {

    private static final String SAMPLE_DATA_FILE = "sample-data.json";

    private final List<LessonData> lessons = readLessons();

    @Test
    void lessons_shouldNotBeEmpty_whenFileIsRead() {
        assertThat(lessons).isNotEmpty();
    }

    @Test
    void lessons_shouldNotUseTheSameTeacherAtTheSameDayAndPair_whenFileIsRead() {
        assertThat(repeatedResources(LessonConflictKind.TEACHER)).isEmpty();
    }

    @Test
    void lessons_shouldNotUseTheSameRoomAtTheSameDayAndPair_whenFileIsRead() {
        assertThat(repeatedResources(LessonConflictKind.ROOM)).isEmpty();
    }

    @Test
    void lessons_shouldNotUseTheSameGroupAtTheSameDayAndPair_whenFileIsRead() {
        assertThat(repeatedResources(LessonConflictKind.GROUP)).isEmpty();
    }

    private List<String> repeatedResources(LessonConflictKind kind) {

        Set<String>  used     = new HashSet<>();
        List<String> repeated = new ArrayList<>();

        for (LessonData lesson : lessons) {

            String dayAndPair = lesson.day() + " " + lesson.pair() + " ";

            List<String> names = switch (kind) {
                case TEACHER -> List.of(lesson.teacher());
                case ROOM    -> List.of(lesson.room());
                case GROUP   -> lesson.groups();
            };

            for (String name : names) {
                if (!used.add(dayAndPair + name)) {
                    repeated.add(dayAndPair + name);
                }
            }

        }

        return repeated;

    }

    private static List<LessonData> readLessons() {
        try (InputStream inputStream = new ClassPathResource(SAMPLE_DATA_FILE).getInputStream()) {
            return JsonMapper.builder().build().readValue(inputStream, SampleData.class).lessons();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + SAMPLE_DATA_FILE, exception);
        }
    }

}
