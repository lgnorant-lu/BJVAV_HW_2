package com.wrongnotebook.repository;

import com.wrongnotebook.entity.PracticeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PracticeRecordRepository extends JpaRepository<PracticeRecord, String> {

    List<PracticeRecord> findByUserId(String userId);

    long countByUserId(String userId);

    long countByUserIdAndIsCorrect(String userId, Boolean isCorrect);

    @Query("SELECT p.subject, COUNT(p), " +
           "SUM(CASE WHEN p.isCorrect = true THEN 1 ELSE 0 END) " +
           "FROM PracticeRecord p WHERE p.user.id = :userId GROUP BY p.subject")
    List<Object[]> getStatsByUserId(@Param("userId") String userId);

    @Query("SELECT p.difficulty, COUNT(p) FROM PracticeRecord p WHERE p.user.id = :userId GROUP BY p.difficulty")
    List<Object[]> groupByDifficulty(@Param("userId") String userId);

    @Modifying
    @Transactional
    void deleteByUserId(String userId);
}
