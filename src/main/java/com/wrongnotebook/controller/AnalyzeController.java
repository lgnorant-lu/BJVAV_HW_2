package com.wrongnotebook.controller;

import com.wrongnotebook.dto.ParsedQuestion;
import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.UserRepository;
import com.wrongnotebook.repository.SubjectRepository;
import com.wrongnotebook.service.AIService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/analyze")
@RequiredArgsConstructor
@Slf4j
public class AnalyzeController {

    private final AIService aiService;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;

    private static final Map<String, String> SUBJECT_NAME_MAP = Map.of(
            "math", "数学", "physics", "物理", "chemistry", "化学",
            "biology", "生物", "english", "英语", "chinese", "语文",
            "history", "历史", "geography", "地理", "politics", "政治"
    );

    @PostMapping
    public ResponseEntity<?> analyzeImage(@RequestBody Map<String, Object> body,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        try {
            String imageBase64 = (String) body.get("imageBase64");
            String mimeType = (String) body.get("mimeType");
            String language = (String) body.getOrDefault("language", "zh");
            String subjectId = (String) body.get("subjectId");

            if (imageBase64 == null || imageBase64.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Missing image data"));
            }

            // Get user grade info
            User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
            Integer grade = calculateGradeNumber(user.getEducationStage(), user.getEnrollmentYear());

            // Infer subject from notebook
            String subjectChinese = null;
            if (subjectId != null) {
                subjectRepository.findById(subjectId).ifPresent(subject -> {
                    // Store in a mutable holder
                });
                var subj = subjectRepository.findById(subjectId).orElse(null);
                if (subj != null) {
                    String inferred = inferSubjectKey(subj.getName());
                    subjectChinese = SUBJECT_NAME_MAP.get(inferred);
                }
            }

            ParsedQuestion result = aiService.analyzeImage(imageBase64, mimeType, language, grade, subjectChinese);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Analysis error: {}", e.getMessage());
            e.printStackTrace(); // 强制打印以防日志截断
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", e.getMessage() != null ? e.getMessage() : "Internal Server Error"));
        }
    }

    private Integer calculateGradeNumber(String stage, Integer enrollmentYear) {
        if (stage == null || enrollmentYear == null) return null;
        int currentYear = java.time.LocalDate.now().getYear();
        int currentMonth = java.time.LocalDate.now().getMonthValue();
        int academicYear = currentMonth >= 9 ? currentYear : currentYear - 1;
        int yearsInSchool = academicYear - enrollmentYear + 1;

        return switch (stage) {
            case "primary" -> Math.min(yearsInSchool, 6);
            case "junior_high" -> Math.min(yearsInSchool + 6, 9);
            case "senior_high" -> Math.min(yearsInSchool + 9, 12);
            default -> null;
        };
    }

    private String inferSubjectKey(String name) {
        if (name == null) return "other";
        String lower = name.toLowerCase();
        if (lower.contains("数学") || lower.contains("math")) return "math";
        if (lower.contains("物理") || lower.contains("physics")) return "physics";
        if (lower.contains("化学") || lower.contains("chem")) return "chemistry";
        if (lower.contains("生物") || lower.contains("bio")) return "biology";
        if (lower.contains("英语") || lower.contains("english")) return "english";
        if (lower.contains("语文") || lower.contains("chinese")) return "chinese";
        return "other";
    }
}
