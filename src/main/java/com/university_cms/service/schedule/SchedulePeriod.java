package com.university_cms.service.schedule;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Objects;

public record SchedulePeriod(LocalDate firstDay, LocalDate lastDay) {

    public SchedulePeriod {

        Objects.requireNonNull(firstDay, "firstDay");
        Objects.requireNonNull(lastDay, "lastDay");

        if (firstDay.isAfter(lastDay)) {
            throw new IllegalArgumentException(
                    "The first day %s is after the last day %s".formatted(firstDay, lastDay));
        }

    }

    public static SchedulePeriod of(LocalDate date, ScheduleView view) {

        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(view, "view");

        return switch (view) {
            case DAY   -> new SchedulePeriod(date, date);
            case MONTH -> new SchedulePeriod(date.withDayOfMonth(1), date.with(TemporalAdjusters.lastDayOfMonth()));
            default    -> throw new IllegalArgumentException("Unknown schedule view " + view);
        };

    }

}
