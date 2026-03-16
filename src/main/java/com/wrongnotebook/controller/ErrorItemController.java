package com.wrongnotebook.controller;

import com.wrongnotebook.entity.*;
import com.wrongnotebook.repository.*;
import com.wrongnotebook.service.FileStorageService;
import com.wrongnotebook.service.VectorIndexService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/error-items")
@RequiredArgsConstructor
@Slf4j
public class ErrorItemController {

    private final ErrorItemRepository errorItemRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final KnowledgeTagRepository tagRepository;
    private final FileStorageService fileStorageService;
    private final VectorIndexService vectorIndexService;

    /**
     * 创建错题（含标签处理、去重检查）
     */
    @PostMapping
    public ResponseEntity<?> createErrorItem(@RequestBody Map<String, Object> body,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();

            String questionText = (String) body.get("questionText");
            String answerText = (String) body.get("answerText");
            String analysis = (String) body.get("analysis");
            String imageBase64 = (String) body.get("originalImageUrl");
            String subjectId = (String) body.get("subjectId");
            String gradeSemester = (String) body.get("gradeSemester");
            String paperLevel = (String) body.get("paperLevel");

            @SuppressWarnings("unchecked")
            List<String> knowledgePoints = body.get("knowledgePoints") instanceof List
                    ? (List<String>) body.get("knowledgePoints") : List.of();

            // 去重检查（2s 窗口）
            if (questionText != null && !questionText.isBlank()) {
                String prefix = questionText.substring(0, Math.min(100, questionText.length())) + "%";
                List<ErrorItem> duplicates = errorItemRepository.findRecentDuplicates(
                        user.getId(), prefix, LocalDateTime.now().minusSeconds(2));
                if (!duplicates.isEmpty()) {
                    log.info("Duplicate detected for user {}", user.getId());
                    return ResponseEntity.ok(Map.of("id", duplicates.get(0).getId(), "duplicate", true));
                }
            }

            // 存储图片到文件系统
            String imagePath = null;
            if (imageBase64 != null && !imageBase64.isBlank()) {
                imagePath = fileStorageService.storeBase64Image(imageBase64, "image/jpeg");
            }

            // 处理标签
            List<KnowledgeTag> tagEntities = new ArrayList<>();
            for (String tagName : knowledgePoints) {
                KnowledgeTag tag = tagRepository.findByNameAndSystemOrUser(tagName, user.getId())
                        .orElseGet(() -> {
                            KnowledgeTag newTag = KnowledgeTag.builder()
                                    .name(tagName).subject("other")
                                    .isSystem(false).user(user).build();
                            return tagRepository.save(newTag);
                        });
                tagEntities.add(tag);
            }

            // 获取 Subject
            Subject subject = subjectId != null ? subjectRepository.findById(subjectId).orElse(null) : null;

            ErrorItem item = ErrorItem.builder()
                    .user(user).subject(subject).imagePath(imagePath)
                    .questionText(questionText).answerText(answerText).analysis(analysis)
                    .knowledgePoints(knowledgePoints.isEmpty() ? "[]" : new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(knowledgePoints))
                    .tags(tagEntities).gradeSemester(gradeSemester).paperLevel(paperLevel)
                    .masteryLevel(0).build();

            errorItemRepository.save(item);
            log.info("✅ ErrorItem created: {}", item.getId());

            // 自动向量化入库（作业增量功能）
            vectorIndexService.indexErrorItem(item);

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", item.getId()));
        } catch (Exception e) {
            log.error("Error creating error item", e);
            return ResponseEntity.internalServerError().body(Map.of("message", "Failed to save error item"));
        }
    }

    /**
     * 分页列表 + 多维筛选
     */
    @GetMapping("/list")
    public ResponseEntity<?> listErrorItems(
            @RequestParam(required = false) String subjectId,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String mastery,
            @RequestParam(required = false) String timeRange,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String gradeSemester,
            @RequestParam(required = false) String paperLevel,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();

            Specification<ErrorItem> spec = (root, cq, cb) -> {
                List<Predicate> predicates = new ArrayList<>();
                predicates.add(cb.equal(root.get("user").get("id"), user.getId()));

                if (subjectId != null) predicates.add(cb.equal(root.get("subject").get("id"), subjectId));
                if (query != null && !query.isBlank()) {
                    Predicate qp = cb.or(
                            cb.like(root.get("questionText"), "%" + query + "%"),
                            cb.like(root.get("analysis"), "%" + query + "%"));
                    predicates.add(qp);
                }
                if (mastery != null) {
                    if ("1".equals(mastery)) predicates.add(cb.greaterThan(root.get("masteryLevel"), 0));
                    else predicates.add(cb.equal(root.get("masteryLevel"), 0));
                }
                if (timeRange != null && !"all".equals(timeRange)) {
                    LocalDateTime since = switch (timeRange) {
                        case "week" -> LocalDateTime.now().minusWeeks(1);
                        case "month" -> LocalDateTime.now().minusMonths(1);
                        default -> null;
                    };
                    if (since != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), since));
                }
                if (tag != null && !tag.isBlank()) {
                    Join<ErrorItem, KnowledgeTag> tagJoin = root.join("tags");
                    predicates.add(cb.equal(tagJoin.get("name"), tag));
                }
                if (gradeSemester != null) predicates.add(cb.like(root.get("gradeSemester"), "%" + gradeSemester + "%"));
                if (paperLevel != null && !"all".equals(paperLevel)) predicates.add(cb.equal(root.get("paperLevel"), paperLevel));

                return cb.and(predicates.toArray(new Predicate[0]));
            };

            PageRequest pageable = PageRequest.of(Math.max(0, page - 1), Math.min(pageSize, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
            Page<ErrorItem> result = errorItemRepository.findAll(spec, pageable);

            List<Map<String, Object>> items = result.getContent().stream().map(this::toMap).collect(Collectors.toList());

            return ResponseEntity.ok(Map.of(
                    "items", items,
                    "total", result.getTotalElements(),
                    "page", page,
                    "pageSize", pageSize,
                    "totalPages", result.getTotalPages()
            ));
        } catch (Exception e) {
            log.error("Error listing items", e);
            return ResponseEntity.internalServerError().body(Map.of("message", "Failed to fetch error items"));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getErrorItem(@PathVariable String id, @AuthenticationPrincipal UserDetails userDetails) {
        return errorItemRepository.findById(id)
                .map(item -> ResponseEntity.ok(toMap(item)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateErrorItem(@PathVariable String id, @RequestBody Map<String, Object> body,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        return errorItemRepository.findById(id).map(item -> {
            if (body.containsKey("questionText")) item.setQuestionText((String) body.get("questionText"));
            if (body.containsKey("answerText")) item.setAnswerText((String) body.get("answerText"));
            if (body.containsKey("analysis")) item.setAnalysis((String) body.get("analysis"));
            if (body.containsKey("userNotes")) item.setUserNotes((String) body.get("userNotes"));
            if (body.containsKey("source")) item.setSource((String) body.get("source"));
            if (body.containsKey("errorType")) item.setErrorType((String) body.get("errorType"));
            errorItemRepository.save(item);
            return ResponseEntity.ok(Map.of("id", item.getId()));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteErrorItem(@PathVariable String id) {
        errorItemRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }

    @DeleteMapping("/clear")
    public ResponseEntity<?> clearErrorItems(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        errorItemRepository.deleteByUserId(user.getId());
        return ResponseEntity.ok(Map.of("message", "All items cleared"));
    }

    @PutMapping("/{id}/mastery")
    public ResponseEntity<?> updateMastery(@PathVariable String id, @RequestBody Map<String, Integer> body) {
        return errorItemRepository.findById(id).map(item -> {
            item.setMasteryLevel(body.getOrDefault("masteryLevel", 0));
            errorItemRepository.save(item);
            return ResponseEntity.ok(Map.of("id", item.getId(), "masteryLevel", item.getMasteryLevel()));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/notes")
    public ResponseEntity<?> updateNotes(@PathVariable String id, @RequestBody Map<String, String> body) {
        return errorItemRepository.findById(id).map(item -> {
            item.setUserNotes(body.get("userNotes"));
            errorItemRepository.save(item);
            return ResponseEntity.ok(Map.of("id", item.getId()));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/batch-delete")
    public ResponseEntity<?> batchDelete(@RequestBody Map<String, List<String>> body) {
        List<String> ids = body.getOrDefault("ids", List.of());
        errorItemRepository.deleteAllById(ids);
        return ResponseEntity.ok(Map.of("deleted", ids.size()));
    }

    private Map<String, Object> toMap(ErrorItem item) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", item.getId());
        map.put("questionText", item.getQuestionText());
        map.put("answerText", item.getAnswerText());
        map.put("analysis", item.getAnalysis());
        map.put("imagePath", item.getImagePath());
        map.put("masteryLevel", item.getMasteryLevel());
        map.put("gradeSemester", item.getGradeSemester());
        map.put("paperLevel", item.getPaperLevel());
        map.put("userNotes", item.getUserNotes());
        map.put("source", item.getSource());
        map.put("errorType", item.getErrorType());
        map.put("createdAt", item.getCreatedAt());
        map.put("tags", item.getTags().stream().map(t -> Map.of("id", t.getId(), "name", t.getName())).toList());
        if (item.getSubject() != null) {
            map.put("subject", Map.of("id", item.getSubject().getId(), "name", item.getSubject().getName()));
        }
        return map;
    }
}
