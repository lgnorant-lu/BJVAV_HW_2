package com.wrongnotebook.controller;

import com.wrongnotebook.dto.ParsedQuestion;
import com.wrongnotebook.entity.*;
import com.wrongnotebook.repository.*;
import com.wrongnotebook.service.AIService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/practice")
@RequiredArgsConstructor
@Slf4j
public class PracticeController {

    private final AIService aiService;
    private final ErrorItemRepository errorItemRepository;
    private final PracticeRecordRepository practiceRecordRepository;
    private final UserRepository userRepository;

    @PostMapping("/generate")
    public ResponseEntity<?> generatePractice(@RequestBody Map<String, Object> body,
                                               @AuthenticationPrincipal UserDetails userDetails) {
        try {
            String errorItemId = (String) body.get("errorItemId");
            String language = (String) body.getOrDefault("language", "zh");
            String difficulty = (String) body.getOrDefault("difficulty", "medium");

            ErrorItem item = errorItemRepository.findById(errorItemId)
                    .orElseThrow(() -> new RuntimeException("Item not found"));

            List<String> tags = List.of();
            try {
                if (item.getKnowledgePoints() != null) {
                    tags = new com.fasterxml.jackson.databind.ObjectMapper()
                            .readValue(item.getKnowledgePoints(),
                                    new com.fasterxml.jackson.core.type.TypeReference<List<String>>(){});
                }
            } catch (Exception e) { /* ignore */ }

            ParsedQuestion similar = aiService.generateSimilarQuestion(
                    item.getQuestionText() != null ? item.getQuestionText() : "",
                    tags, language, difficulty);

            // Inject subject from DB
            if (item.getSubject() != null) {
                similar.setSubject(item.getSubject().getName());
            }

            return ResponseEntity.ok(similar);
        } catch (Exception e) {
            log.error("Error generating practice", e);
            return ResponseEntity.internalServerError().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/record")
    public ResponseEntity<?> recordPractice(@RequestBody Map<String, Object> body,
                                             @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        PracticeRecord record = PracticeRecord.builder()
                .user(user)
                .subject((String) body.get("subject"))
                .difficulty((String) body.get("difficulty"))
                .isCorrect(body.get("isCorrect") instanceof Boolean ? (Boolean) body.get("isCorrect") : null)
                .build();
        practiceRecordRepository.save(record);
        return ResponseEntity.ok(Map.of("id", record.getId()));
    }
}
