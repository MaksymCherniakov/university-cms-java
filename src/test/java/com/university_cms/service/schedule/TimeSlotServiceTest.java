package com.university_cms.service.schedule;

import com.university_cms.dto.form.schedule.TimeSlotForm;
import com.university_cms.dto.row.schedule.TimeSlotRow;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.repository.schedule.TimeSlotRepository;
import com.university_cms.service.mapper.schedule.TimeSlotMapperImpl;
import com.university_cms.service.mapper.schedule.TimeSlotMapper;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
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

    /** The real generated mapper, so the tests check that the form fields really get into the pair. */
    @Spy
    private TimeSlotMapper timeSlotMapper = new TimeSlotMapperImpl();

    @InjectMocks
    private TimeSlotService timeSlotService;

    @Test
    void findAllRows_shouldTurnPairsIntoRowsInTimetableOrder_whenPairsExist() {

        TimeSlot timeSlot = new TimeSlot(PAIR_NUMBER, START_TIME, END_TIME, BREAK_MINUTES);

        when(timeSlotRepository.findAllOrderedByPairNumber()).thenReturn(List.of(timeSlot));

        assertThat(timeSlotService.findAllRows())
                .containsExactly(new TimeSlotRow(null, PAIR_NUMBER, START_TIME, END_TIME, BREAK_MINUTES));

    }

    @Test
    void update_shouldChangeAllFields_whenTimeSlotExists() {

        TimeSlot timeSlot = new TimeSlot(2, LocalTime.of(10, 15), LocalTime.of(11, 45), 10);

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

        TimeSlotForm form = timeSlotForm();

        assertThatThrownBy(() -> timeSlotService.update(TIME_SLOT_ID, form))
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
