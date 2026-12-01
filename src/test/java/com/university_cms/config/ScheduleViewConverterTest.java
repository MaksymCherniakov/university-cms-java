package com.university_cms.config;

import com.university_cms.service.schedule.ScheduleView;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScheduleViewConverterTest {

    private final ScheduleViewConverter converter = new ScheduleViewConverter();

    @Test
    void convert_shouldReturnDay_whenValueIsLowerCaseDay() {
        assertThat(converter.convert("day")).isEqualTo(ScheduleView.DAY);
    }

    @Test
    void convert_shouldReturnMonth_whenValueIsLowerCaseMonth() {
        assertThat(converter.convert("month")).isEqualTo(ScheduleView.MONTH);
    }

    @Test
    void convert_shouldReturnMonth_whenValueIsUpperCaseMonth() {
        assertThat(converter.convert("MONTH")).isEqualTo(ScheduleView.MONTH);
    }

    @Test
    void convert_shouldThrowIllegalArgumentException_whenValueIsNotAPeriod() {
        assertThatThrownBy(() -> converter.convert("week")).isInstanceOf(IllegalArgumentException.class);
    }

}
