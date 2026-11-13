package com.university_cms.model.enums;

/**
 * How often the lessons of a series repeat. Stored in the database by name.
 */
public enum LessonFrequency {
    EVERY_WEEK(1),
    EVERY_TWO_WEEKS(2);

    private final int weeks;

    LessonFrequency(int weeks) {
        this.weeks = weeks;
    }

    /** Number of weeks between two lessons of the series, e.g. for {@code date.plusWeeks(frequency.getWeeks())}. */
    public int getWeeks() {
        return weeks;
    }

}
