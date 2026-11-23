package com.university_cms.model.university;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Student group. "group" is a reserved word in PostgreSQL, so the table is called student_groups.
 * The name has three digits: the first one is the year of study, the other two are the group number.
 */
@Entity
@Table(name = "student_groups")
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    /** The inverse side of Student.group: the link is stored in students.group_id. */
    @OneToMany(mappedBy = "group")
    private List<Student> students = new ArrayList<>();

    /** For JPA only: Hibernate creates the object with it when it reads a row. */
    protected Group() {
    }

    /** Students are added later with addStudent. */
    public Group(String name, Faculty faculty) {
        this.name    = name;
        this.faculty = faculty;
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

    public Faculty getFaculty() {
        return faculty;
    }

    public void setFaculty(Faculty faculty) {
        this.faculty = faculty;
    }

    public List<Student> getStudents() {
        return students;
    }

    /** Keeps both sides of the link in sync: the student leaves their previous group. */
    public void addStudent(Student student) {

        Group previousGroup = student.getGroup();

        if (previousGroup != null) {
            previousGroup.removeStudent(student);
        }

        students.add(student);

        student.setGroup(this);

    }

    public void removeStudent(Student student) {

        students.remove(student);

        student.setGroup(null);

    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Group group)) {
            return false;
        }
        return id != null && id.equals(group.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
