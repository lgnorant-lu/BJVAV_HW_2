package com.wrongnotebook.controller;

import com.wrongnotebook.entity.Subject;
import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.ErrorItemRepository;
import com.wrongnotebook.repository.SubjectRepository;
import com.wrongnotebook.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notebooks")
@RequiredArgsConstructor
@Slf4j
public class SubjectController {

    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final ErrorItemRepository errorItemRepository;

    @GetMapping
    public ResponseEntity<?> listNotebooks(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        List<Map<String, Object>> notebooks = subjectRepository.findByUserId(user.getId())
                .stream()
                .map(s -> Map.<String, Object>of(
                        "id", s.getId(),
                        "name", s.getName(),
                        "errorCount", s.getErrorItems().size(),
                        "createdAt", s.getCreatedAt()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(notebooks);
    }

    @PostMapping
    public ResponseEntity<?> createNotebook(@RequestBody Map<String, String> body,
                                             @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        String name = body.get("name");
        if (name == null || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Name is required"));
        }
        if (subjectRepository.existsByNameAndUserId(name, user.getId())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Notebook already exists"));
        }
        Subject subject = Subject.builder().name(name).user(user).build();
        subjectRepository.save(subject);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", subject.getId(), "name", subject.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getNotebook(@PathVariable String id) {
        return subjectRepository.findById(id)
                .map(s -> ResponseEntity.ok(Map.of(
                        "id", s.getId(),
                        "name", s.getName(),
                        "errorCount", s.getErrorItems().size(),
                        "createdAt", s.getCreatedAt()
                )))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateNotebook(@PathVariable String id, @RequestBody Map<String, String> body) {
        return subjectRepository.findById(id).map(s -> {
            s.setName(body.getOrDefault("name", s.getName()));
            subjectRepository.save(s);
            return ResponseEntity.ok(Map.of("id", s.getId(), "name", s.getName()));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteNotebook(@PathVariable String id) {
        subjectRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}
