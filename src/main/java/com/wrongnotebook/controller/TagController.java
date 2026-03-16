package com.wrongnotebook.controller;

import com.wrongnotebook.entity.KnowledgeTag;
import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.KnowledgeTagRepository;
import com.wrongnotebook.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final KnowledgeTagRepository tagRepository;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> listTags(@RequestParam(required = false) String subject,
                                       @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        List<KnowledgeTag> rootTags;
        if (subject != null && !subject.isBlank()) {
            rootTags = tagRepository.findBySubjectAndIsSystemTrueAndParentIsNull(subject);
        } else {
            rootTags = tagRepository.findByParentIsNull();
        }

        List<Map<String, Object>> tree = rootTags.stream()
                .map(this::toTree)
                .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of("tags", tree));
    }

    private Map<String, Object> toTree(KnowledgeTag tag) {
        // 使用 LinkedHashMap 保证顺序 (虽然这里没严格要求)
        Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("id", tag.getId());
        map.put("name", tag.getName());
        map.put("code", tag.getCode() != null ? tag.getCode() : null);
        map.put("isSystem", tag.getIsSystem());
        map.put("children", tag.getChildren().stream()
                .sorted(java.util.Comparator.comparing(KnowledgeTag::getTagOrder))
                .map(this::toTree)
                .collect(Collectors.toList()));
        return map;
    }

    @PostMapping
    public ResponseEntity<?> createTag(@RequestBody Map<String, String> body,
                                        @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        String name = body.get("name");
        String subject = body.getOrDefault("subject", "other");

        if (name == null || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Name required"));
        }

        var existing = tagRepository.findByNameAndSystemOrUser(name, user.getId());
        if (existing.isPresent()) {
            return ResponseEntity.ok(toMap(existing.get()));
        }

        KnowledgeTag tag = KnowledgeTag.builder()
                .name(name).subject(subject).isSystem(false).user(user).build();
        tagRepository.save(tag);
        return ResponseEntity.status(HttpStatus.CREATED).body(toMap(tag));
    }

    @GetMapping("/stats")
    public ResponseEntity<?> tagStats(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        List<Object[]> stats = tagRepository.countTagsBySubject(user.getId());
        List<Map<String, Object>> result = stats.stream()
                .map(row -> Map.<String, Object>of("subject", row[0], "count", row[1]))
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/suggestions")
    public ResponseEntity<?> suggestions(@RequestParam String subject) {
        List<KnowledgeTag> tags = tagRepository.findSystemLeafTagsBySubject(subject);
        return ResponseEntity.ok(tags.stream().map(KnowledgeTag::getName).collect(Collectors.toList()));
    }

    private Map<String, Object> toMap(KnowledgeTag tag) {
        return Map.of(
                "id", tag.getId(),
                "name", tag.getName(),
                "subject", tag.getSubject(),
                "isSystem", tag.getIsSystem(),
                "parentId", tag.getParent() != null ? tag.getParent().getId() : ""
        );
    }
}
