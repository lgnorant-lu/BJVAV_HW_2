package com.wrongnotebook.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;

/**
 * 向量数据库配置（作业增量功能）
 * 使用 Spring AI SimpleVectorStore（基于内存 + JSON 文件持久化）
 */
@Configuration
@Slf4j
public class VectorStoreConfig {

    @Value("${app.vector-store-path:./data/vector-store.json}")
    private String vectorStorePath;

    @Bean
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();

        // 如果已有持久化文件，加载向量数据
        File vectorFile = new File(vectorStorePath);
        if (vectorFile.exists()) {
            store.load(vectorFile);
            log.info("📦 VectorStore loaded from: {}", vectorFile.getAbsolutePath());
        } else {
            log.info("📦 VectorStore initialized (empty), will persist to: {}", vectorFile.getAbsolutePath());
            // 确保目录存在
            vectorFile.getParentFile().mkdirs();
        }

        return store;
    }
}
