package com.wrongnotebook.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "practice_records")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PracticeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 学科 */
    private String subject;

    /** easy, medium, hard, harder */
    private String difficulty;

    /** 是否答对 */
    private Boolean isCorrect;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
