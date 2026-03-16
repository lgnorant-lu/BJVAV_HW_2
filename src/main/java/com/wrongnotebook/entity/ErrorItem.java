package com.wrongnotebook.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "error_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ErrorItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    /** 图片文件路径（文件系统存储） */
    private String imagePath;

    /** 原始 OCR 文字 */
    @Column(columnDefinition = "TEXT")
    private String ocrText;

    // ===== AI Analysis =====

    /** 解析后的题目文本 */
    @Column(columnDefinition = "TEXT")
    private String questionText;

    /** AI 提供的答案 */
    @Column(columnDefinition = "TEXT")
    private String answerText;

    /** AI 解析/讲解 */
    @Column(columnDefinition = "TEXT")
    private String analysis;

    /** [DEPRECATED] JSON string of knowledge points — kept for migration */
    @Column(columnDefinition = "TEXT")
    private String knowledgePoints;

    // ===== Tags: many-to-many =====

    @ManyToMany
    @JoinTable(
        name = "error_item_tags",
        joinColumns = @JoinColumn(name = "error_item_id"),
        inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    @Builder.Default
    private List<KnowledgeTag> tags = new ArrayList<>();

    // ===== User Metadata =====

    /** 来源，如 "期中考试" */
    private String source;

    /** 错误类型，如 "计算", "概念" */
    private String errorType;

    /** 用户笔记 */
    @Column(columnDefinition = "TEXT")
    private String userNotes;

    /** 掌握程度: 0=新题, 1=复习中, 2=已掌握 */
    @Builder.Default
    private Integer masteryLevel = 0;

    /** 年级学期，如 "初二上学期" */
    private String gradeSemester;

    /** 试卷等级，如 "A", "B" */
    private String paperLevel;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "errorItem", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ReviewSchedule> reviewSchedules = new ArrayList<>();
}
