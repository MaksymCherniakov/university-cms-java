package com.university_cms.service.schedule;

import com.university_cms.dto.form.schedule.TimeSlotForm;
import com.university_cms.dto.row.schedule.TimeSlotRow;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.repository.schedule.TimeSlotRepository;
import com.university_cms.service.mapper.schedule.TimeSlotMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;
    private final TimeSlotMapper     timeSlotMapper;

    public TimeSlotService(TimeSlotRepository timeSlotRepository, TimeSlotMapper timeSlotMapper) {
        this.timeSlotRepository = timeSlotRepository;
        this.timeSlotMapper     = timeSlotMapper;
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

        TimeSlot timeSlot = new TimeSlot(form.getPairNumber(), form.getStartTime(), form.getEndTime(),
                form.getBreakMinutes());

        return timeSlotRepository.save(timeSlot);

    }

    @Transactional
    public TimeSlot update(Long id, TimeSlotForm form) {

        TimeSlot timeSlot = findById(id);

        timeSlotMapper.update(form, timeSlot);

        return timeSlot;

    }

    /** Fails with DataIntegrityViolationException if lessons still refer to the pair. */
    @Transactional
    public void deleteById(Long id) {
        timeSlotRepository.deleteById(id);
    }

}
