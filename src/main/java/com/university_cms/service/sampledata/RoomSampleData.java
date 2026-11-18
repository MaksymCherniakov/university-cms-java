package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.RoomData;
import com.university_cms.model.Room;
import com.university_cms.repository.RoomRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Creates the rooms of sample-data.json.
 */
@Component
@Profile("create-sample-data")
public class RoomSampleData {

    private final RoomRepository roomRepository;

    public RoomSampleData(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    public List<Room> create(List<RoomData> roomDataList) {

        List<Room> rooms = roomDataList.stream()
                .map(RoomSampleData::room)
                .toList();

        roomRepository.saveAll(rooms);

        return rooms;

    }

    private static Room room(RoomData roomData) {

        Room room = new Room();
        room.setBuilding(roomData.building());
        room.setName(roomData.name());
        room.setCapacity(roomData.capacity());

        return room;

    }

}
