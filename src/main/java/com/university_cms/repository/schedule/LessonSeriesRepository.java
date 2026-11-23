package com.university_cms.repository.schedule;

import com.university_cms.model.schedule.LessonSeries;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LessonSeriesRepository extends JpaRepository<LessonSeries, Long> {
}
