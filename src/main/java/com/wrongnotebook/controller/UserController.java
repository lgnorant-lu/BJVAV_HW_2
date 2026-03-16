package com.wrongnotebook.controller;

import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    public ResponseEntity<?> getProfile(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        return ResponseEntity.ok(Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "name", user.getName() != null ? user.getName() : "",
                "role", user.getRole(),
                "educationStage", user.getEducationStage() != null ? user.getEducationStage() : "",
                "enrollmentYear", user.getEnrollmentYear() != null ? user.getEnrollmentYear() : 0
        ));
    }

    @PatchMapping
    public ResponseEntity<?> updateProfile(@AuthenticationPrincipal UserDetails userDetails,
                                           @RequestBody Map<String, Object> body) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();

        if (body.containsKey("name")) user.setName((String) body.get("name"));
        if (body.containsKey("educationStage")) user.setEducationStage((String) body.get("educationStage"));
        if (body.containsKey("enrollmentYear")) {
            Object year = body.get("enrollmentYear");
            if (year instanceof Number) {
                user.setEnrollmentYear(((Number) year).intValue());
            } else if (year instanceof String) {
                try {
                    user.setEnrollmentYear(Integer.parseInt((String) year));
                } catch (NumberFormatException e) { /* ignore */ }
            }
        }
        if (body.containsKey("password") && body.get("password") != null && !((String) body.get("password")).isBlank()) {
            user.setPassword(passwordEncoder.encode((String) body.get("password")));
        }

        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Profile updated"));
    }
}
