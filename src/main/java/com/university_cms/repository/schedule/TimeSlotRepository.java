package com.university_cms.repository.schedule;

import com.university_cms.model.schedule.TimeSlot;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    /** The pair grid in timetable order: pair 1, pair 2, ... */
    default List<TimeSlot> findAllOrderedByPairNumber() {
        return findAll(Sort.by("pairNumber"));
    }

}
