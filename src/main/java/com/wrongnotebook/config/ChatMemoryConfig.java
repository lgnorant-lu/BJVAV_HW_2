package com.wrongnotebook.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;

/**
 * 会话记忆配置
 */
@Configuration
@Slf4j
@lombok.RequiredArgsConstructor
public class ChatMemoryConfig {

    private final MongoTemplate mongoTemplate;

    @Bean
    @ConditionalOnProperty(name = "app.chat-memory-type", havingValue = "mongodb")
    public ChatMemory mongoChatMemory() {
        log.info("🧠 ChatMemory initialized: MongoDBChatMemory");
        return new com.wrongnotebook.service.MongoDBChatMemory(mongoTemplate);
    }

    @Bean
    @ConditionalOnProperty(name = "app.chat-memory-type", havingValue = "in-memory", matchIfMissing = true)
    public ChatMemory inMemoryChatMemory() {
        log.info("🧠 ChatMemory initialized: InMemoryChatMemory (Fallback)");
        return new InMemoryChatMemory();
    }
}
