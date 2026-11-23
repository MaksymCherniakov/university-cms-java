package com.university_cms.model.university;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "faculties")
public class Faculty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "short_name", nullable = false, unique = true, length = 20)
    private String shortName;

    /** For JPA only: Hibernate creates the object with it when it reads a row. */
    protected Faculty() {
    }

    public Faculty(String name, String shortName) {
        this.name      = name;
        this.shortName = shortName;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Faculty faculty)) {
            return false;
        }
        return id != null && id.equals(faculty.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
