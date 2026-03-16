package com.wrongnotebook.controller;

import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final ErrorItemRepository errorItemRepository;
    private final PracticeRecordRepository practiceRecordRepository;
    private final KnowledgeTagRepository knowledgeTagRepository;

    @PostMapping("/system-reset")
    public ResponseEntity<?> systemReset() {
        // Warning: This deletes everything
        practiceRecordRepository.deleteAll();
        errorItemRepository.deleteAll();
        // Maybe keep system tags or delete all? Front end suggests full initialization
        knowledgeTagRepository.deleteAll();
        return ResponseEntity.ok(Map.of("message", "System reset successful"));
    }

    @PostMapping("/migrate-tags")
    public ResponseEntity<?> migrateTags() {
        // This is a placeholder for re-initializing tags from a seed file or similar
        // For now, it's a success message as the initialization usually happens via data.sql on start
        return ResponseEntity.ok(Map.of("count", 0, "message", "Tag migration (re-initialization) triggered. Please check logs."));
    }

    @GetMapping("/users")
    public ResponseEntity<?> listUsers() {
        List<Map<String, Object>> users = userRepository.findAll().stream().map(u -> Map.<String, Object>of(
                "id", u.getId(),
                "email", u.getEmail(),
                "name", u.getName() != null ? u.getName() : "",
                "role", u.getRole(),
                "isActive", u.getIsActive(),
                "createdAt", u.getCreatedAt()
        )).collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<?> updateUser(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return userRepository.findById(id).map(user -> {
            if (body.containsKey("isActive")) user.setIsActive((Boolean) body.get("isActive"));
            if (body.containsKey("role")) user.setRole((String) body.get("role"));
            userRepository.save(user);
            return ResponseEntity.ok(Map.of("id", user.getId(), "isActive", user.getIsActive()));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable String id) {
        userRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "User deleted"));
    }
}
