package com.university_cms.dto.row.schedule;

/**
 * One row of the room table.
 */
public record RoomRow(Long id, String building, String name, Integer capacity) {
}
