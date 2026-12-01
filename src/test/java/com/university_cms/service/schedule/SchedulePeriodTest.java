package com.university_cms.service.schedule;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SchedulePeriodTest {

    private static final SchedulePeriod DECEMBER         = new SchedulePeriod(LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 31));
    private static final SchedulePeriod APRIL            = new SchedulePeriod(LocalDate.of(2026, 4, 1),
            LocalDate.of(2026, 4, 30));
    private static final SchedulePeriod LEAP_FEBRUARY    = new SchedulePeriod(LocalDate.of(2028, 2, 1),
            LocalDate.of(2028, 2, 29));
    private static final SchedulePeriod REGULAR_FEBRUARY = new SchedulePeriod(LocalDate.of(2027, 2, 1),
            LocalDate.of(2027, 2, 28));

    private static final LocalDate MIDDLE_OF_DECEMBER         = LocalDate.of(2026, 12, 15);
    private static final LocalDate MIDDLE_OF_APRIL            = LocalDate.of(2026, 4, 15);
    private static final LocalDate MIDDLE_OF_LEAP_FEBRUARY    = LocalDate.of(2028, 2, 10);
    private static final LocalDate MIDDLE_OF_REGULAR_FEBRUARY = LocalDate.of(2027, 2, 10);

    @Test
    void of_shouldReturnOnlyTheChosenDay_whenViewIsDay() {
        assertThat(SchedulePeriod.of(MIDDLE_OF_DECEMBER, ScheduleView.DAY))
                .isEqualTo(new SchedulePeriod(MIDDLE_OF_DECEMBER, MIDDLE_OF_DECEMBER));
    }

    @Test
    void of_shouldReturnOnlyTheChosenDay_whenViewIsDayAndDateIsLastDayOfMonth() {
        assertThat(SchedulePeriod.of(DECEMBER.lastDay(), ScheduleView.DAY))
                .isEqualTo(new SchedulePeriod(DECEMBER.lastDay(), DECEMBER.lastDay()));
    }

    @Test
    void of_shouldReturnWholeMonth_whenViewIsMonthAndDateIsInTheMiddleOfMonth() {
        assertThat(SchedulePeriod.of(MIDDLE_OF_DECEMBER, ScheduleView.MONTH)).isEqualTo(DECEMBER);
    }

    @Test
    void of_shouldReturnWholeMonth_whenViewIsMonthAndDateIsFirstDayOfMonth() {
        assertThat(SchedulePeriod.of(DECEMBER.firstDay(), ScheduleView.MONTH)).isEqualTo(DECEMBER);
    }

    @Test
    void of_shouldReturnWholeMonth_whenViewIsMonthAndDateIsLastDayOfYear() {
        assertThat(SchedulePeriod.of(DECEMBER.lastDay(), ScheduleView.MONTH)).isEqualTo(DECEMBER);
    }

    @Test
    void of_shouldEndOnThirtiethDay_whenMonthHasThirtyDays() {
        assertThat(SchedulePeriod.of(MIDDLE_OF_APRIL, ScheduleView.MONTH)).isEqualTo(APRIL);
    }

    @Test
    void of_shouldEndOnTwentyNinthOfFebruary_whenYearIsLeap() {
        assertThat(SchedulePeriod.of(MIDDLE_OF_LEAP_FEBRUARY, ScheduleView.MONTH)).isEqualTo(LEAP_FEBRUARY);
    }

    @Test
    void of_shouldEndOnTwentyEighthOfFebruary_whenYearIsNotLeap() {
        assertThat(SchedulePeriod.of(MIDDLE_OF_REGULAR_FEBRUARY, ScheduleView.MONTH)).isEqualTo(REGULAR_FEBRUARY);
    }

    @Test
    void of_shouldThrowNullPointerException_whenViewIsNull() {
        assertThatThrownBy(() -> SchedulePeriod.of(MIDDLE_OF_DECEMBER, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("view");
    }

    @Test
    void of_shouldThrowNullPointerException_whenDateIsNull() {
        assertThatThrownBy(() -> SchedulePeriod.of(null, ScheduleView.DAY))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("date");
    }

    @Test
    void constructor_shouldThrowIllegalArgumentException_whenFirstDayIsAfterLastDay() {

        LocalDate firstDay = DECEMBER.lastDay();
        LocalDate lastDay  = DECEMBER.firstDay();

        assertThatThrownBy(() -> new SchedulePeriod(firstDay, lastDay))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void constructor_shouldThrowNullPointerException_whenFirstDayIsNull() {

        LocalDate lastDay = DECEMBER.lastDay();

        assertThatThrownBy(() -> new SchedulePeriod(null, lastDay))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("firstDay");

    }

    @Test
    void constructor_shouldThrowNullPointerException_whenLastDayIsNull() {

        LocalDate firstDay = DECEMBER.firstDay();

        assertThatThrownBy(() -> new SchedulePeriod(firstDay, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("lastDay");

    }

}
