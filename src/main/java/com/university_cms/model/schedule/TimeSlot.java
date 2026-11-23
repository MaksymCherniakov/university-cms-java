package com.university_cms.model.schedule;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalTime;

/**
 * Pair in the timetable grid: number, time and the break after it (e.g. pair 1 is 08:30-10:00, break 15 min).
 */
@Entity
@Table(name = "time_slots")
public class TimeSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pair_number", nullable = false, unique = true)
    private int pairNumber;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    /** 10 to 25 minutes. */
    @Column(name = "break_minutes", nullable = false)
    private int breakMinutes;

    /** For JPA only: Hibernate creates the object with it when it reads a row. */
    protected TimeSlot() {
    }

    public TimeSlot(int pairNumber, LocalTime startTime, LocalTime endTime, int breakMinutes) {
        this.pairNumber   = pairNumber;
        this.startTime    = startTime;
        this.endTime      = endTime;
        this.breakMinutes = breakMinutes;
    }

    public Long getId() {
        return id;
    }

    public int getPairNumber() {
        return pairNumber;
    }

    public void setPairNumber(int pairNumber) {
        this.pairNumber = pairNumber;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public int getBreakMinutes() {
        return breakMinutes;
    }

    public void setBreakMinutes(int breakMinutes) {
        this.breakMinutes = breakMinutes;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TimeSlot timeSlot)) {
            return false;
        }
        return id != null && id.equals(timeSlot.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
