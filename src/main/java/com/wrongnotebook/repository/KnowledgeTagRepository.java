package com.wrongnotebook.repository;

import com.wrongnotebook.entity.KnowledgeTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface KnowledgeTagRepository extends JpaRepository<KnowledgeTag, String> {

    /** 查找系统标签或用户自定义标签 */
    @Query("SELECT t FROM KnowledgeTag t WHERE t.name = :name " +
           "AND (t.isSystem = true OR t.user.id = :userId)")
    Optional<KnowledgeTag> findByNameAndSystemOrUser(
        @Param("name") String name,
        @Param("userId") String userId
    );

    /** 按学科获取系统叶子节点标签 */
    @Query("SELECT t FROM KnowledgeTag t WHERE t.subject = :subject " +
           "AND t.isSystem = true AND t.children IS EMPTY ORDER BY t.tagOrder")
    List<KnowledgeTag> findSystemLeafTagsBySubject(@Param("subject") String subject);

    /** 按学科获取所有系统标签 */
    List<KnowledgeTag> findBySubjectAndIsSystemTrue(String subject);

    /** 获取顶层标签（parentId 为 null） */
    List<KnowledgeTag> findBySubjectAndParentIsNullAndNameIn(String subject, List<String> names);

    /** 获取子标签 */
    List<KnowledgeTag> findByParentId(String parentId);

    /** 获取学科顶级系统标签 */
    List<KnowledgeTag> findBySubjectAndIsSystemTrueAndParentIsNull(String subject);

    /** 获取所有顶级标签 */
    List<KnowledgeTag> findByParentIsNull();

    /** 统计各学科的标签数 */
    @Query("SELECT t.subject, COUNT(t) FROM KnowledgeTag t WHERE " +
           "(t.isSystem = true OR t.user.id = :userId) GROUP BY t.subject")
    List<Object[]> countTagsBySubject(@Param("userId") String userId);
}
