package com.university_cms.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    /** For JPA only: Hibernate creates the object with it when it reads a row. */
    protected Department() {
    }

    public Department(String name, Faculty faculty) {
        this.name    = name;
        this.faculty = faculty;
    }

    /** Changes all fields at once, so a new field cannot be forgotten when the department is edited. */
    public void update(String name, Faculty faculty) {
        this.name    = name;
        this.faculty = faculty;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Faculty getFaculty() {
        return faculty;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Department department)) {
            return false;
        }
        return id != null && id.equals(department.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
