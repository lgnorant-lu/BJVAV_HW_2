package com.wrongnotebook.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "chat_messages")
public class ChatMessageDocument {
    @Id
    private String id;
    
    @Indexed
    private String conversationId;
    
    private MessageType type;
    private String content;
    private Map<String, Object> metadata;
    
    @Indexed
    private long timestamp;
}
