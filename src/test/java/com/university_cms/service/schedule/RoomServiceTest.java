package com.university_cms.service.schedule;

import com.university_cms.dto.form.schedule.RoomForm;
import com.university_cms.dto.row.schedule.RoomRow;
import com.university_cms.model.schedule.Room;
import com.university_cms.repository.schedule.RoomRepository;
import com.university_cms.service.mapper.schedule.RoomMapperImpl;
import com.university_cms.service.mapper.schedule.RoomMapper;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    private static final Long ROOM_ID = 1L;

    private static final int ROOM_CAPACITY = 40;

    private static final String ROOM_NAME     = "301";
    private static final String ROOM_BUILDING = "Main";

    @Mock
    private RoomRepository roomRepository;

    /** The real generated mapper, so the tests check that the form fields really get into the room. */
    @Spy
    private RoomMapper roomMapper = new RoomMapperImpl();

    @InjectMocks
    private RoomService roomService;

    @Test
    void findAllRows_shouldTurnRoomsIntoRows_whenRoomsExist() {

        Room room = new Room(ROOM_BUILDING, ROOM_NAME, ROOM_CAPACITY);

        when(roomRepository.findAll(any(Sort.class))).thenReturn(List.of(room));

        assertThat(roomService.findAllRows())
                .containsExactly(new RoomRow(null, ROOM_BUILDING, ROOM_NAME, ROOM_CAPACITY));

    }

    @Test
    void update_shouldChangeAllFields_whenRoomExists() {

        Room room = new Room("Old building", "100", 10);

        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));

        Room updatedRoom = roomService.update(ROOM_ID, roomForm());

        assertThat(updatedRoom.getName()).isEqualTo(ROOM_NAME);
        assertThat(updatedRoom.getBuilding()).isEqualTo(ROOM_BUILDING);
        assertThat(updatedRoom.getCapacity()).isEqualTo(ROOM_CAPACITY);

    }

    @Test
    void update_shouldThrowEntityNotFoundException_whenRoomDoesNotExist() {

        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.empty());

        RoomForm form = roomForm();

        assertThatThrownBy(() -> roomService.update(ROOM_ID, form))
                .isInstanceOf(EntityNotFoundException.class);

    }

    private static RoomForm roomForm() {

        RoomForm form = new RoomForm();
        form.setName(ROOM_NAME);
        form.setBuilding(ROOM_BUILDING);
        form.setCapacity(ROOM_CAPACITY);

        return form;

    }

}
