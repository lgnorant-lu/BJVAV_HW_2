package com.wrongnotebook.repository;

import com.wrongnotebook.entity.ErrorItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ErrorItemRepository extends JpaRepository<ErrorItem, String>,
        JpaSpecificationExecutor<ErrorItem> {

    Page<ErrorItem> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    List<ErrorItem> findByUserIdAndSubjectId(String userId, String subjectId);

    long countByUserId(String userId);

    long countByUserIdAndMasteryLevel(String userId, Integer masteryLevel);

    /** 去重检查: 2s 内同用户同题目前缀 */
    @Query("SELECT e FROM ErrorItem e WHERE e.user.id = :userId " +
           "AND e.questionText LIKE :prefix " +
           "AND e.createdAt >= :since")
    List<ErrorItem> findRecentDuplicates(
        @Param("userId") String userId,
        @Param("prefix") String prefix,
        @Param("since") LocalDateTime since
    );

    @Query("SELECT e.subject.name, COUNT(e) FROM ErrorItem e WHERE e.user.id = :userId GROUP BY e.subject.name")
    List<Object[]> countByUserIdGroupBySubject(@Param("userId") String userId);

    @Query("SELECT SUBSTRING(CAST(e.createdAt AS string), 6, 5) as day, COUNT(e) " +
           "FROM ErrorItem e WHERE e.user.id = :userId GROUP BY day ORDER BY day ASC")
    List<Object[]> countByUserIdGroupByDate(@Param("userId") String userId);

    @Modifying
    @Transactional
    void deleteByUserIdAndSubjectId(String userId, String subjectId);

    @Modifying
    @Transactional
    void deleteByUserId(String userId);
}
