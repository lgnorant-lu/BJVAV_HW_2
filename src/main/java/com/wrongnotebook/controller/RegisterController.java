package com.wrongnotebook.controller;

import com.wrongnotebook.dto.RegisterRequest;
import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.UserRepository;
import com.wrongnotebook.security.JwtTokenProvider;
import com.wrongnotebook.dto.AuthResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/register")
@RequiredArgsConstructor
@Slf4j
public class RegisterController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${app.allow-registration:true}")
    private boolean allowRegistration;

    @PostMapping
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (!allowRegistration) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Registration is currently disabled"));
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email already registered"));
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .educationStage(request.getEducationStage())
                .enrollmentYear(request.getEnrollmentYear())
                .role("user")
                .isActive(true)
                .build();

        userRepository.save(user);
        log.info("✅ User registered: {}", user.getEmail());

        String token = jwtTokenProvider.generateToken(user.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthResponse(token, user.getEmail(), user.getName(), user.getRole(), user.getId()));
    }

    @GetMapping("/status")
    public ResponseEntity<?> registrationStatus() {
        return ResponseEntity.ok(Map.of("allowRegistration", allowRegistration));
    }
}
