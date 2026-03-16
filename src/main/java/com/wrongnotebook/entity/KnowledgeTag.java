package com.wrongnotebook.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "knowledge_tags", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"subject", "name", "user_id", "parent_id"})
}, indexes = {
    @Index(name = "idx_tag_parent", columnList = "parent_id"),
    @Index(name = "idx_tag_subject", columnList = "subject")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class KnowledgeTag {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    /** 标签名，如 "勾股定理" */
    @Column(nullable = false)
    private String name;

    /** 学科: math, physics, chemistry, biology, english 等 */
    @Column(nullable = false)
    private String subject;

    /** 邻接表自引用 —— 父节点 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private KnowledgeTag parent;

    /** 子节点 */
    @OneToMany(mappedBy = "parent")
    @Builder.Default
    private List<KnowledgeTag> children = new ArrayList<>();

    /** 排序 */
    @Builder.Default
    private Integer tagOrder = 0;

    /** 编码，如 "1.2.1" */
    private String code;

    /** 系统预设标签 vs 用户自定义 */
    @Builder.Default
    private Boolean isSystem = false;

    /** 用户自定义标签的所有者 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    /** 与错题的多对多关系（被动端） */
    @ManyToMany(mappedBy = "tags")
    @Builder.Default
    private List<ErrorItem> errorItems = new ArrayList<>();

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
