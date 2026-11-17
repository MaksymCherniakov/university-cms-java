package com.university_cms.repository;

import com.university_cms.dto.row.RoomRow;
import com.university_cms.model.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    @Query("""
            SELECT room.id, room.building, room.name, room.capacity
            FROM Room room
            ORDER BY room.building, room.name
            """)
    List<RoomRow> findAllRows();

}
