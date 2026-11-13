package com.university_cms.service;

import com.university_cms.dto.TimeSlotForm;
import com.university_cms.model.TimeSlot;
import com.university_cms.repository.TimeSlotRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimeSlotServiceTest {

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @InjectMocks
    private TimeSlotService timeSlotService;

    @Test
    void update_changesAllFields_whenTimeSlotExists() {
        TimeSlot timeSlot = new TimeSlot();
        when(timeSlotRepository.findById(1L)).thenReturn(Optional.of(timeSlot));

        TimeSlot updatedTimeSlot = timeSlotService.update(1L, timeSlotForm());

        assertThat(updatedTimeSlot.getPairNumber()).isEqualTo(1);
        assertThat(updatedTimeSlot.getStartTime()).isEqualTo(LocalTime.of(8, 30));
        assertThat(updatedTimeSlot.getEndTime()).isEqualTo(LocalTime.of(10, 0));
        assertThat(updatedTimeSlot.getBreakMinutes()).isEqualTo(15);
    }

    @Test
    void update_throwsEntityNotFoundException_whenTimeSlotDoesNotExist() {
        when(timeSlotRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> timeSlotService.update(1L, timeSlotForm()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private static TimeSlotForm timeSlotForm() {
        TimeSlotForm form = new TimeSlotForm();
        form.setPairNumber(1);
        form.setStartTime(LocalTime.of(8, 30));
        form.setEndTime(LocalTime.of(10, 0));
        form.setBreakMinutes(15);
        return form;
    }
}
