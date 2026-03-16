package com.wrongnotebook.service;

import com.wrongnotebook.entity.ErrorItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * 向量索引服务（作业增量功能）
 * 职责：在错题保存后自动提取文本 → Embedding → 存入 VectorStore
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class VectorIndexService {

    private final SimpleVectorStore vectorStore;

    @Value("${app.vector-store-path:./data/vector-store.json}")
    private String vectorStorePath;

    /**
     * 将错题索引到向量数据库
     * 提取 questionText + analysis 作为文档内容，附加元数据用于后续检索过滤
     */
    public void indexErrorItem(ErrorItem item) {
        try {
            // 构建文档内容
            StringBuilder contentBuilder = new StringBuilder();

            if (item.getQuestionText() != null && !item.getQuestionText().isBlank()) {
                contentBuilder.append("题目：").append(item.getQuestionText()).append("\n\n");
            }
            if (item.getAnswerText() != null && !item.getAnswerText().isBlank()) {
                contentBuilder.append("答案：").append(item.getAnswerText()).append("\n\n");
            }
            if (item.getAnalysis() != null && !item.getAnalysis().isBlank()) {
                contentBuilder.append("解析：").append(item.getAnalysis());
            }

            String content = contentBuilder.toString().trim();
            if (content.isEmpty()) {
                log.warn("⚠️ Skip indexing: empty content for ErrorItem {}", item.getId());
                return;
            }

            // 构建元数据（用于检索时的过滤条件）
            Map<String, Object> metadata = Map.of(
                "errorItemId", item.getId(),
                "userId", item.getUser().getId(),
                "subject", item.getSubject() != null ? item.getSubject().getName() : "未知",
                "masteryLevel", item.getMasteryLevel() != null ? item.getMasteryLevel() : 0
            );

            // 创建 Document 并加入 VectorStore
            Document doc = new Document(content, metadata);
            vectorStore.add(List.of(doc));

            // 持久化到 JSON 文件
            persistVectorStore();

            log.info("✅ ErrorItem indexed to VectorStore: {} (content length: {})",
                    item.getId(), content.length());

        } catch (Exception e) {
            // 向量化失败不应阻断主流程
            log.error("❌ Failed to index ErrorItem {}: {}", item.getId(), e.getMessage(), e);
        }
    }

    /**
     * 批量重建向量索引（用于数据迁移或修复）
     */
    public void reindexAll(List<ErrorItem> items) {
        log.info("🔄 Reindexing {} error items...", items.size());
        for (ErrorItem item : items) {
            indexErrorItem(item);
        }
        log.info("✅ Reindex complete: {} items processed", items.size());
    }

    /**
     * 持久化向量存储到文件
     */
    private void persistVectorStore() {
        try {
            File file = new File(vectorStorePath);
            file.getParentFile().mkdirs();
            vectorStore.save(file);
        } catch (Exception e) {
            log.warn("⚠️ Failed to persist vector store: {}", e.getMessage());
        }
    }
}
