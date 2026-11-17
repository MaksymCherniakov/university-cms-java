package com.university_cms.repository;

import com.university_cms.model.LessonSeries;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LessonSeriesRepository extends JpaRepository<LessonSeries, Long> {
}
