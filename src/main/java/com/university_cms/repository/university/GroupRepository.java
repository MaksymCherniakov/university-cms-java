package com.university_cms.repository.university;

import com.university_cms.model.university.Group;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupRepository extends JpaRepository<Group, Long> {

    @Override
    @EntityGraph(attributePaths = {"faculty", "students"})
    List<Group> findAll(Sort sort);

    @EntityGraph(attributePaths = {"faculty"})
    List<Group> findAllWithFacultyBy(Sort sort);

    @EntityGraph(attributePaths = {"faculty"})
    Optional<Group> findWithFacultyById(Long id);

}
