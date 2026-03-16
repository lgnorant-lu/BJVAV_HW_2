package com.wrongnotebook.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 智能问答服务（作业增量功能 — 核心）
 *
 * 实现 RAG (Retrieval-Augmented Generation) 流程：
 * 1. 接收用户自然语言提问
 * 2. 从向量数据库检索相似错题（个人知识库）
 * 3. 结合历史会话记忆 + 检索结果构建增强 Prompt
 * 4. 调用 AI 生成回答
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ChatService {

    private final ChatClient.Builder chatClientBuilder;
    private final SimpleVectorStore vectorStore;
    private final ChatMemory chatMemory;

    private static final String SYSTEM_PROMPT = """
            你是一位智能错题本学习助手，专门帮助学生复习和理解错题。你的职责是：

            1. **错题查找**：当学生问"帮我找找关于XXX的错题"时，根据检索到的相似错题进行回答。
            2. **题目讲解**：当学生说"这道XXX的题我不太懂，能讲讲吗？"时，结合检索到的相关错题内容，给出详细清晰的讲解。
            3. **知识点串联**：将相关错题的知识点串联起来，帮助学生建立知识体系。
            4. **学习建议**：根据学生的错题情况，给出针对性的学习建议。

            **回答规则**：
            - 使用简体中文回答
            - 数学公式使用 LaTeX 格式（行内 $...$，块级 $$...$$）
            - 回答要详细、有条理
            - 如果检索到了相关错题，要引用和讲解它们
            - 如果没有找到相关错题，要诚实告知并给出一般性的指导
            """;

    /**
     * RAG 问答核心方法
     *
     * @param userMessage  用户的自然语言提问
     * @param sessionId    会话 ID（用于隔离不同对话）
     * @param userId       用户 ID（用于检索该用户的错题）
     * @return 包含 AI 回复和相关错题的响应
     */
    public Map<String, Object> chat(String userMessage, String sessionId, String userId) {
        log.info("💬 Chat request: userId={}, sessionId={}, message={}", userId, sessionId,
                userMessage.substring(0, Math.min(50, userMessage.length())));

        // ===== Step 1: 向量检索 — 从用户的个人错题库中搜索相似内容 =====
        List<Document> similarDocs = List.of();
        try {
            // 调试：首先获取不带过滤和阈值的所有相关结果，观察得分
            SearchRequest debugRequest = SearchRequest.builder()
                    .query(userMessage)
                    .topK(10)
                    .similarityThreshold(0.0) // 获取所有哪怕是一丁点相关的
                    .build();
            List<Document> allResults = vectorStore.similaritySearch(debugRequest);
            
            log.debug("🕵️ RAG DEBUG: Raw search returned {} results total", allResults.size());
            for (Document d : allResults) {
                log.debug("  - Doc ID: {}, Score: {}, Metadata: {}", d.getId(), d.getScore(), d.getMetadata());
            }

            SearchRequest searchRequest = SearchRequest.builder()
                    .query(userMessage)
                    .topK(5)  // 检索最相关的 5 道错题
                    .similarityThreshold(0.1) // 降低阈值进行排查
                    .build();

            similarDocs = vectorStore.similaritySearch(searchRequest);

            // 过滤：只保留当前用户的错题
            similarDocs = similarDocs.stream()
                    .filter(doc -> userId.equals(doc.getMetadata().get("userId")))
                    .limit(3) // 最终只取 Top 3
                    .collect(Collectors.toList());

            log.info("🔍 Vector search returned {} relevant documents (after userId filter) for user {}", similarDocs.size(), userId);
        } catch (Exception e) {
            log.warn("⚠️ Vector search failed: {}", e.getMessage());
        }

        // ===== Step 2: 构建增强 Prompt（注入检索到的错题作为上下文） =====
        String context = "";
        if (!similarDocs.isEmpty()) {
            StringBuilder sb = new StringBuilder("以下是从学生错题本中检索到的相关错题：\n\n");
            for (int i = 0; i < similarDocs.size(); i++) {
                Document doc = similarDocs.get(i);
                sb.append("--- 错题 ").append(i + 1).append(" ---\n");
                sb.append(doc.getText()).append("\n");
                if (doc.getMetadata().containsKey("subject")) {
                    sb.append("学科：").append(doc.getMetadata().get("subject")).append("\n");
                }
                sb.append("\n");
            }
            context = sb.toString();
        }

        String enhancedUserMessage = context.isEmpty()
                ? userMessage
                : context + "\n---\n\n学生的问题：" + userMessage;

        // ===== Step 3: 使用 ChatClient + ChatMemory Advisor 生成回复 =====
        String conversationId = userId + ":" + (sessionId != null ? sessionId : "default");

        try {
            ChatClient chatClient = chatClientBuilder.build();

            String reply = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(enhancedUserMessage)
                    .advisors(MessageChatMemoryAdvisor.builder(chatMemory)
                            .conversationId(conversationId)
                            .build())
                    .call()
                    .content();

            log.info("✅ Chat response generated: {} chars", reply != null ? reply.length() : 0);

            // ===== Step 4: 构建响应 =====
            List<Map<String, Object>> references = similarDocs.stream().map(doc -> {
                Map<String, Object> ref = new LinkedHashMap<>();
                ref.put("content", doc.getText().substring(0, Math.min(200, doc.getText().length())) + "...");
                ref.put("subject", doc.getMetadata().getOrDefault("subject", "未知"));
                ref.put("errorItemId", doc.getMetadata().getOrDefault("errorItemId", ""));
                ref.put("score", doc.getScore());
                return ref;
            }).collect(Collectors.toList());

            return Map.of(
                    "reply", reply != null ? reply : "抱歉，我无法生成回答。",
                    "references", references,
                    "sessionId", sessionId != null ? sessionId : "default"
            );

        } catch (Exception e) {
            log.error("❌ Chat error: {}", e.getMessage(), e);
            return Map.of(
                    "reply", "抱歉，处理您的问题时遇到了错误：" + e.getMessage(),
                    "references", List.of(),
                    "sessionId", sessionId != null ? sessionId : "default"
            );
        }
    }
}
