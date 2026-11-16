package com.university_cms.model.enums;

import java.time.Period;
import java.time.temporal.TemporalAmount;

/**
 * How often the lessons of a series repeat. Stored in the database by name.
 */
public enum LessonFrequency {
    EVERY_WEEK(Period.ofWeeks(1)),
    EVERY_TWO_WEEKS(Period.ofWeeks(2));

    private final TemporalAmount period;

    LessonFrequency(TemporalAmount period) {
        this.period = period;
    }

    /** Time between two lessons of the series, e.g. for {@code date.plus(frequency.getPeriod())}. */
    public TemporalAmount getPeriod() {
        return period;
    }

}
