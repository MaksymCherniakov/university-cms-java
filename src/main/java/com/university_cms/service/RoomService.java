package com.university_cms.service;

import com.university_cms.dto.RoomForm;
import com.university_cms.model.Room;
import com.university_cms.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    public List<Room> findAll() {
        return roomRepository.findAll();
    }

    public Room findById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Room %d not found".formatted(id)));
    }

    @Transactional
    public Room create(RoomForm form) {

        Room room = new Room();

        copyFormToEntity(room, form);

        return roomRepository.save(room);

    }

    @Transactional
    public Room update(Long id, RoomForm form) {

        Room room = findById(id);

        copyFormToEntity(room, form);

        return room;

    }

    /** Fails with DataIntegrityViolationException if lessons still refer to the room (US-52). */
    @Transactional
    public void deleteById(Long id) {
        roomRepository.deleteById(id);
    }

    private static void copyFormToEntity(Room room, RoomForm form) {
        room.setName(form.getName());
        room.setBuilding(form.getBuilding());
        room.setCapacity(form.getCapacity());
    }

}
