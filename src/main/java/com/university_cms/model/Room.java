package com.university_cms.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Room. The name is unique inside a building.
 */
@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 100)
    private String building;

    @Column(nullable = false)
    private int capacity;

    /** For JPA only: Hibernate creates the object with it when it reads a row. */
    protected Room() {
    }

    public Room(String building, String name, int capacity) {
        this.building = building;
        this.name     = name;
        this.capacity = capacity;
    }

    /** Changes all fields at once, so a new field cannot be forgotten when the room is edited. */
    public void update(String building, String name, int capacity) {
        this.building = building;
        this.name     = name;
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBuilding() {
        return building;
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Room room)) {
            return false;
        }
        return id != null && id.equals(room.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
