package com.university_cms.service;

import com.university_cms.dto.RoomForm;
import com.university_cms.model.Room;
import com.university_cms.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;

    @InjectMocks
    private RoomService roomService;

    @Test
    void update_changesAllFields_whenRoomExists() {
        Room room = new Room();
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

        Room updatedRoom = roomService.update(1L, roomForm());

        assertThat(updatedRoom.getName()).isEqualTo("301");
        assertThat(updatedRoom.getBuilding()).isEqualTo("Main");
        assertThat(updatedRoom.getCapacity()).isEqualTo(40);
    }

    @Test
    void update_throwsEntityNotFoundException_whenRoomDoesNotExist() {
        when(roomRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roomService.update(1L, roomForm()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private static RoomForm roomForm() {
        RoomForm form = new RoomForm();
        form.setName("301");
        form.setBuilding("Main");
        form.setCapacity(40);
        return form;
    }
}
