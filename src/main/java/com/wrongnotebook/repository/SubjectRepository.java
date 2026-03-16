package com.wrongnotebook.repository;

import com.wrongnotebook.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, String> {
    List<Subject> findByUserId(String userId);
    Optional<Subject> findByNameAndUserId(String name, String userId);
    boolean existsByNameAndUserId(String name, String userId);
}
