package com.wrongnotebook.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AI 解析结果 DTO（对应 TS 中的 ParsedQuestion）
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ParsedQuestion {
    private String questionText;
    private String answerText;
    private String analysis;
    private String subject;
    private List<String> knowledgePoints;
    private Boolean requiresImage;
}
