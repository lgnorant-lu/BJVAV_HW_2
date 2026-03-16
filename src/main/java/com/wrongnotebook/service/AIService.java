package com.wrongnotebook.service;

import com.wrongnotebook.dto.ParsedQuestion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.Media;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI 服务层核心实现
 * 使用 Spring AI ChatClient（OpenAI-compatible）
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AIService {

    private final ChatClient.Builder chatClientBuilder;
    private final PromptService promptService;

    private static final List<String> VALID_SUBJECTS = List.of(
            "数学", "物理", "化学", "生物", "英语", "语文", "历史", "地理", "政治", "其他"
    );

    /**
     * 图片分析：OCR + AI 解析题目
     */
    public ParsedQuestion analyzeImage(String imageBase64, String mimeType,
                                        String language, Integer grade, String subjectChinese) {
        String prompt = promptService.generateAnalyzePrompt(
                language != null ? language : "zh", grade, subjectChinese);

        log.info("🔍 AI Image Analysis: mimeType={}, grade={}, subject={}", mimeType, grade, subjectChinese);

        // Build multimodal message with image
        String effectiveMimeType = mimeType != null ? mimeType : "image/jpeg";
        // Remove data URL prefix if present
        String base64Data = imageBase64;
        if (base64Data != null && base64Data.contains(",")) {
            base64Data = base64Data.substring(base64Data.indexOf(",") + 1);
        }

        final String finalMimeType = effectiveMimeType;
        final String finalBase64Data = base64Data;

        log.info("🔍 AI Image Analysis: mimeType={}, grade={}, subject={}", finalMimeType, grade, subjectChinese);
        log.debug("📝 Prompt: {}", prompt);

        String responseText = retryOperation(() -> {
            ChatClient client = chatClientBuilder.build();
            return client.prompt()
                    .user(u -> {
                                byte[] imgData = java.util.Base64.getDecoder().decode(finalBase64Data);
                                org.springframework.core.io.ByteArrayResource resource = new org.springframework.core.io.ByteArrayResource(imgData);
                                u.text(prompt).media(MimeType.valueOf(finalMimeType), resource);
                            })
                    .call()
                    .content();
        });

        log.info("🤖 AI Raw Response length: {}", responseText != null ? responseText.length() : 0);
        log.debug("🤖 AI Raw Response: {}", responseText);
        return parseAnalyzeResponse(responseText);
    }

    /**
     * 生成相似练习题
     */
    public ParsedQuestion generateSimilarQuestion(String originalQuestion,
                                                   List<String> knowledgePoints,
                                                   String language, String difficulty) {
        String prompt = promptService.generateSimilarPrompt(
                language != null ? language : "zh",
                originalQuestion, knowledgePoints,
                difficulty != null ? difficulty : "medium");

        log.info("🎯 Generate Similar Question: difficulty={}", difficulty);

        String responseText = retryOperation(() -> {
            ChatClient client = chatClientBuilder.build();
            return client.prompt()
                    .user(prompt)
                    .call()
                    .content();
        });

        return parseSimilarResponse(responseText);
    }

    /**
     * 重新解题
     */
    public Map<String, Object> reanswerQuestion(String questionText, String subject, String imageBase64) {
        String prompt = promptService.generateReanswerPrompt("zh", questionText, subject);
        log.info("📝 Reanswer Question: subject={}", subject);

        String responseText = retryOperation(() -> {
            ChatClient client = chatClientBuilder.build();
            if (imageBase64 != null && !imageBase64.isBlank()) {
                String base64Data = imageBase64.contains(",") ? 
                                    imageBase64.substring(imageBase64.indexOf(",") + 1) : 
                                    imageBase64;
                return client.prompt()
                        .user(u -> {
                                    byte[] imgData = java.util.Base64.getDecoder().decode(base64Data);
                                    org.springframework.core.io.ByteArrayResource resource = new org.springframework.core.io.ByteArrayResource(imgData);
                                    u.text(prompt).media(MimeType.valueOf("image/jpeg"), resource);
                                })
                        .call()
                        .content();
            } else {
                return client.prompt()
                        .user(prompt)
                        .call()
                        .content();
            }
        });

        String answerText = extractTag(responseText, "answer_text");
        String analysis = extractTag(responseText, "analysis");
        String kpRaw = extractTag(responseText, "knowledge_points");
        List<String> kps = kpRaw != null
                ? Arrays.stream(kpRaw.split("[,，\\n]"))
                    .map(String::trim).filter(s -> !s.isEmpty()).toList()
                : List.of();

        return Map.of(
                "answerText", answerText != null ? answerText : "",
                "analysis", analysis != null ? analysis : "",
                "knowledgePoints", kps
        );
    }

    // ===== Response Parsing =====

    private ParsedQuestion parseAnalyzeResponse(String text) {
        if (text == null || text.isBlank()) {
            throw new RuntimeException("Empty response from AI");
        }

        String questionText = extractTag(text, "question_text");
        String answerText = extractTag(text, "answer_text");
        String analysis = extractTag(text, "analysis");
        String subjectRaw = extractTag(text, "subject");
        String kpRaw = extractTag(text, "knowledge_points");
        String reqImgRaw = extractTag(text, "requires_image");

        log.debug("🧩 Parsed questionText: {}", questionText != null ? "OK" : "MISSING");
        log.debug("🧩 Parsed answerText: {}", answerText != null ? "OK" : "MISSING");
        log.debug("🧩 Parsed analysis: {}", analysis != null ? "OK" : "MISSING");
        log.debug("🧩 Parsed subject: {}", subjectRaw);
        log.debug("🧩 Parsed knowledgePoints: {}", kpRaw);
        log.debug("🧩 Parsed requiresImage: {}", reqImgRaw);

        if (questionText == null || answerText == null || analysis == null) {
            log.error("Missing critical XML tags in AI response: {}", text.substring(0, Math.min(text.length(), 500)));
            throw new RuntimeException("Invalid AI response: Missing critical XML tags");
        }

        String subject = "其他";
        if (subjectRaw != null) {
            String trimmed = subjectRaw.trim();
            subject = VALID_SUBJECTS.contains(trimmed) ? trimmed : "其他";
        }

        List<String> knowledgePoints = kpRaw != null
                ? Arrays.stream(kpRaw.split("[,，\\n]"))
                    .map(String::trim).filter(s -> !s.isEmpty()).toList()
                : List.of();

        boolean requiresImage = "true".equalsIgnoreCase(reqImgRaw != null ? reqImgRaw.trim() : "false");

        return ParsedQuestion.builder()
                .questionText(questionText)
                .answerText(answerText)
                .analysis(analysis)
                .subject(subject)
                .knowledgePoints(knowledgePoints)
                .requiresImage(requiresImage)
                .build();
    }

    private ParsedQuestion parseSimilarResponse(String text) {
        if (text == null || text.isBlank()) {
            throw new RuntimeException("Empty response from AI");
        }

        String questionText = extractTag(text, "question_text");
        String answerText = extractTag(text, "answer_text");
        String analysis = extractTag(text, "analysis");

        return ParsedQuestion.builder()
                .questionText(questionText != null ? questionText : "")
                .answerText(answerText != null ? answerText : "")
                .analysis(analysis != null ? analysis : "")
                .subject("其他")
                .knowledgePoints(List.of())
                .requiresImage(false)
                .build();
    }

    /**
     * Extract content between XML-like tags
     */
    private String extractTag(String text, String tagName) {
        if (text == null) return null;
        String startTag = "<" + tagName + ">";
        String endTag = "</" + tagName + ">";
        int startIdx = text.indexOf(startTag);
        int endIdx = text.lastIndexOf(endTag);
        if (startIdx == -1 || endIdx == -1 || startIdx >= endIdx) return null;
        return text.substring(startIdx + startTag.length(), endIdx).trim();
    }

    /**
     * Retry with exponential backoff (3 attempts: 1s, 2s, 4s)
     */
    private String retryOperation(java.util.function.Supplier<String> operation) {
        int maxRetries = 3;
        Exception lastError = null;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                return operation.get();
            } catch (Exception e) {
                lastError = e;
                String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
                boolean retryable = msg.contains("timeout") || msg.contains("503")
                        || msg.contains("502") || msg.contains("429")
                        || msg.contains("connect") || msg.contains("network");

                if (!retryable || attempt == maxRetries) {
                    throw new RuntimeException("AI operation failed after " + attempt + " attempts: " + e.getMessage(), e);
                }

                long delay = (long) Math.pow(2, attempt - 1) * 1000;
                log.warn("⚠️ AI retry {}/{}, delay {}ms: {}", attempt, maxRetries, delay, msg);
                try { Thread.sleep(delay); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
        throw new RuntimeException("AI operation failed", lastError);
    }
}
