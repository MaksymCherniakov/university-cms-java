package com.university_cms.service;

import com.university_cms.dto.form.TimeSlotForm;
import com.university_cms.dto.row.TimeSlotRow;
import com.university_cms.model.TimeSlot;
import com.university_cms.repository.TimeSlotRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimeSlotServiceTest {

    private static final Long TIME_SLOT_ID = 1L;

    private static final int       PAIR_NUMBER   = 1;
    private static final LocalTime START_TIME    = LocalTime.of(8, 30);
    private static final LocalTime END_TIME      = LocalTime.of(10, 0);
    private static final int       BREAK_MINUTES = 15;

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @InjectMocks
    private TimeSlotService timeSlotService;

    @Test
    void findAllRows_shouldTurnPairsIntoRowsInTimetableOrder_whenPairsExist() {

        TimeSlot timeSlot = new TimeSlot();
        timeSlot.setPairNumber(PAIR_NUMBER);
        timeSlot.setStartTime(START_TIME);
        timeSlot.setEndTime(END_TIME);
        timeSlot.setBreakMinutes(BREAK_MINUTES);

        when(timeSlotRepository.findAllOrderedByPairNumber()).thenReturn(List.of(timeSlot));

        assertThat(timeSlotService.findAllRows())
                .containsExactly(new TimeSlotRow(null, PAIR_NUMBER, START_TIME, END_TIME, BREAK_MINUTES));

    }

    @Test
    void update_shouldChangeAllFields_whenTimeSlotExists() {

        TimeSlot timeSlot = new TimeSlot();

        when(timeSlotRepository.findById(TIME_SLOT_ID)).thenReturn(Optional.of(timeSlot));

        TimeSlot updatedTimeSlot = timeSlotService.update(TIME_SLOT_ID, timeSlotForm());

        assertThat(updatedTimeSlot.getPairNumber()).isEqualTo(PAIR_NUMBER);
        assertThat(updatedTimeSlot.getStartTime()).isEqualTo(START_TIME);
        assertThat(updatedTimeSlot.getEndTime()).isEqualTo(END_TIME);
        assertThat(updatedTimeSlot.getBreakMinutes()).isEqualTo(BREAK_MINUTES);

    }

    @Test
    void update_shouldThrowEntityNotFoundException_whenTimeSlotDoesNotExist() {

        when(timeSlotRepository.findById(TIME_SLOT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> timeSlotService.update(TIME_SLOT_ID, timeSlotForm()))
                .isInstanceOf(EntityNotFoundException.class);

    }

    private static TimeSlotForm timeSlotForm() {

        TimeSlotForm form = new TimeSlotForm();
        form.setPairNumber(PAIR_NUMBER);
        form.setStartTime(START_TIME);
        form.setEndTime(END_TIME);
        form.setBreakMinutes(BREAK_MINUTES);

        return form;

    }

}
