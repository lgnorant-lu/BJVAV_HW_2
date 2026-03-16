package com.wrongnotebook.service;

import com.wrongnotebook.model.ChatMessageDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 题目一：实现自定义 MongoDB 聊天记忆存储
 */
@Slf4j
@RequiredArgsConstructor
public class MongoDBChatMemory implements ChatMemory {

    private final MongoTemplate mongoTemplate;

    @Override
    public void add(String conversationId, List<Message> messages) {
        List<ChatMessageDocument> documents = messages.stream()
                .map(message -> ChatMessageDocument.builder()
                        .conversationId(conversationId)
                        .type(message.getMessageType())
                        .content(message.getText())
                        .metadata(message.getMetadata())
                        .timestamp(System.currentTimeMillis())
                        .build())
                .collect(Collectors.toList());
        
        mongoTemplate.insert(documents, ChatMessageDocument.class);
        log.debug("💾 MongoDB ChatMemory: Saved {} messages for {}", messages.size(), conversationId);
    }

    @Override
    public List<Message> get(String conversationId, int lastN) {
        // 实现最近 N 条消息查询
        Query query = new Query(Criteria.where("conversationId").is(conversationId))
                .with(Sort.by(Sort.Direction.DESC, "timestamp"))
                .limit(lastN);
        
        List<ChatMessageDocument> documents = mongoTemplate.find(query, ChatMessageDocument.class);
        
        // 反序列化并按时间正序排列给 AI
        return documents.stream()
                .sorted(java.util.Comparator.comparingLong(ChatMessageDocument::getTimestamp))
                .map(this::toMessage)
                .collect(Collectors.toList());
    }

    @Override
    public void clear(String conversationId) {
        Query query = new Query(Criteria.where("conversationId").is(conversationId));
        mongoTemplate.remove(query, ChatMessageDocument.class);
        log.info("🧹 MongoDB ChatMemory: Cleared {}", conversationId);
    }

    /**
     * 实现消息的反序列化
     */
    private Message toMessage(ChatMessageDocument doc) {
        return switch (doc.getType()) {
            case USER -> new UserMessage(doc.getContent());
            case ASSISTANT -> new AssistantMessage(doc.getContent());
            case SYSTEM -> new SystemMessage(doc.getContent());
            default -> new UserMessage(doc.getContent()); // Fallback
        };
    }
}
