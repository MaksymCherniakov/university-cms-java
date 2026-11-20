package com.university_cms.dto.row.schedule;

import java.time.LocalTime;

/**
 * One row of the pair (time slot) table.
 */
public record TimeSlotRow(Long id, Integer pairNumber, LocalTime startTime, LocalTime endTime, Integer breakMinutes) {
}
