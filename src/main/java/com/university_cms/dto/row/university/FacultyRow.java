package com.university_cms.dto.row.university;

/**
 * One row of the faculty table. The repository builds it directly in the query, so the page gets only
 * the fields it shows and never touches the entity.
 */
public record FacultyRow(Long id, String name, String shortName) {
}
