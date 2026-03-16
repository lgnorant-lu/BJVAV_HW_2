package com.wrongnotebook.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "review_schedules")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReviewSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "error_item_id", nullable = false)
    private ErrorItem errorItem;

    private LocalDateTime scheduledFor;

    private LocalDateTime completedAt;

    /** 复习结果 */
    private Boolean isCorrect;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
