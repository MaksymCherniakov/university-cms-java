package com.university_cms.service.sampledata;

import com.university_cms.model.Room;
import com.university_cms.repository.RoomRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sample rooms: five ordinary rooms (one for every sample group) and one big lecture hall.
 */
@Component
@Profile("create-sample-data")
public class RoomSampleData {

    private final RoomRepository roomRepository;

    public RoomSampleData(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    public List<Room> create() {

        List<Room> rooms = List.of(
                room("Main", "101", 30),
                room("Main", "102", 30),
                room("Main", "201", 40),
                room("Main", "202", 40),
                room("Library", "12", 20),
                room("Main", "301", 120));

        roomRepository.saveAll(rooms);

        return rooms;

    }

    private static Room room(String building, String name, int capacity) {

        Room room = new Room();
        room.setBuilding(building);
        room.setName(name);
        room.setCapacity(capacity);

        return room;

    }

}
