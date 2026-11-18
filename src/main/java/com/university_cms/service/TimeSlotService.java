package com.university_cms.service;

import com.university_cms.dto.form.TimeSlotForm;
import com.university_cms.dto.row.TimeSlotRow;
import com.university_cms.model.TimeSlot;
import com.university_cms.repository.TimeSlotRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;

    public TimeSlotService(TimeSlotRepository timeSlotRepository) {
        this.timeSlotRepository = timeSlotRepository;
    }

    /** The pair grid in timetable order. */
    public List<TimeSlot> findAll() {
        return timeSlotRepository.findAllOrderedByPairNumber();
    }

    public List<TimeSlotRow> findAllRows() {
        return timeSlotRepository.findAllOrderedByPairNumber().stream()
                .map(TimeSlotService::toRow)
                .toList();
    }

    private static TimeSlotRow toRow(TimeSlot timeSlot) {
        return new TimeSlotRow(timeSlot.getId(), timeSlot.getPairNumber(), timeSlot.getStartTime(),
                timeSlot.getEndTime(), timeSlot.getBreakMinutes());
    }

    public TimeSlot findById(Long id) {
        return timeSlotRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Time slot %d not found".formatted(id)));
    }

    @Transactional
    public TimeSlot create(TimeSlotForm form) {

        TimeSlot timeSlot = new TimeSlot();

        copyFormToEntity(timeSlot, form);

        return timeSlotRepository.save(timeSlot);

    }

    @Transactional
    public TimeSlot update(Long id, TimeSlotForm form) {

        TimeSlot timeSlot = findById(id);

        copyFormToEntity(timeSlot, form);

        return timeSlot;

    }

    /** Fails with DataIntegrityViolationException if lessons still refer to the pair. */
    @Transactional
    public void deleteById(Long id) {
        timeSlotRepository.deleteById(id);
    }

    private static void copyFormToEntity(TimeSlot timeSlot, TimeSlotForm form) {

        timeSlot.setPairNumber(form.getPairNumber());
        timeSlot.setStartTime(form.getStartTime());
        timeSlot.setEndTime(form.getEndTime());
        timeSlot.setBreakMinutes(form.getBreakMinutes());

    }

}
