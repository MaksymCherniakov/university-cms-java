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

/**
 * School subject (what the task calls a "course").
 */
@Entity
@Table(name = "subjects")
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 50)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    /** For JPA only: Hibernate creates the object with it when it reads a row. */
    protected Subject() {
    }

    public Subject(String name, String code, Department department) {
        this.name       = name;
        this.code       = code;
        this.department = department;
    }

    /** Changes all fields at once, so a new field cannot be forgotten when the subject is edited. */
    public void update(String name, String code, Department department) {
        this.name       = name;
        this.code       = code;
        this.department = department;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public Department getDepartment() {
        return department;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Subject subject)) {
            return false;
        }
        return id != null && id.equals(subject.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
