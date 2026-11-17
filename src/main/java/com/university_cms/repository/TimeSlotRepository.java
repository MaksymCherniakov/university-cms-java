package com.university_cms.repository;

import com.university_cms.dto.row.TimeSlotRow;
import com.university_cms.model.TimeSlot;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    /** The pair grid in timetable order: pair 1, pair 2, ... */
    default List<TimeSlot> findAllOrderedByPairNumber() {
        return findAll(Sort.by("pairNumber"));
    }

    @Query("""
            SELECT timeSlot.id, timeSlot.pairNumber, timeSlot.startTime, timeSlot.endTime, timeSlot.breakMinutes
            FROM TimeSlot timeSlot
            ORDER BY timeSlot.pairNumber
            """)
    List<TimeSlotRow> findAllRows();

}
