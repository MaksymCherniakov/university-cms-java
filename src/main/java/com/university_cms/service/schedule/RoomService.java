package com.university_cms.service.schedule;

import com.university_cms.dto.form.schedule.RoomForm;
import com.university_cms.dto.row.schedule.RoomRow;
import com.university_cms.model.schedule.Room;
import com.university_cms.repository.schedule.RoomRepository;
import com.university_cms.service.mapper.schedule.RoomMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomMapper     roomMapper;

    public RoomService(RoomRepository roomRepository, RoomMapper roomMapper) {
        this.roomRepository = roomRepository;
        this.roomMapper     = roomMapper;
    }

    public List<Room> findAll() {
        return roomRepository.findAll();
    }

    public List<RoomRow> findAllRows() {
        return roomRepository.findAll(Sort.by("building", "name")).stream()
                .map(RoomService::toRow)
                .toList();
    }

    private static RoomRow toRow(Room room) {
        return new RoomRow(room.getId(), room.getBuilding(), room.getName(), room.getCapacity());
    }

    public Room findById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Room %d not found".formatted(id)));
    }

    @Transactional
    public Room create(RoomForm form) {

        Room room = new Room(form.getBuilding(), form.getName(), form.getCapacity());

        return roomRepository.save(room);

    }

    @Transactional
    public Room update(Long id, RoomForm form) {

        Room room = findById(id);

        roomMapper.update(form, room);

        return room;

    }

    /** Fails with DataIntegrityViolationException if lessons still refer to the room. */
    @Transactional
    public void deleteById(Long id) {
        roomRepository.deleteById(id);
    }

}
