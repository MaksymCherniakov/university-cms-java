package com.university_cms.model.schedule;

import com.university_cms.model.enums.LessonFrequency;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Series of repeated lessons: every week or every two weeks until a given date.
 */
@Entity
@Table(name = "lesson_series")
public class LessonSeries {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "lesson_frequency", nullable = false, length = 20)
    private LessonFrequency lessonFrequency;

    @Column(name = "until_date", nullable = false)
    private LocalDate untilDate;

    public Long getId() {
        return id;
    }

    public LessonFrequency getLessonFrequency() {
        return lessonFrequency;
    }

    public void setLessonFrequency(LessonFrequency lessonFrequency) {
        this.lessonFrequency = lessonFrequency;
    }

    public LocalDate getUntilDate() {
        return untilDate;
    }

    public void setUntilDate(LocalDate untilDate) {
        this.untilDate = untilDate;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof LessonSeries lessonSeries)) {
            return false;
        }
        return id != null && id.equals(lessonSeries.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
