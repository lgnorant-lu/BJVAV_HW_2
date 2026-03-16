package com.wrongnotebook.repository;

import com.wrongnotebook.entity.ReviewSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewScheduleRepository extends JpaRepository<ReviewSchedule, String> {
    List<ReviewSchedule> findByErrorItemId(String errorItemId);
}
