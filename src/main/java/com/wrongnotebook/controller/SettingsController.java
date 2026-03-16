package com.wrongnotebook.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
@Slf4j
public class SettingsController {

    @Value("${spring.ai.openai.api-key:}")
    private String apiKey;

    @Value("${spring.ai.openai.base-url:}")
    private String baseUrl;

    @Value("${spring.ai.openai.chat.options.model:}")
    private String model;

    @GetMapping
    public ResponseEntity<?> getSettings() {
        return ResponseEntity.ok(Map.of(
                "aiProvider", "openai",
                "openai", Map.of(
                        "baseUrl", baseUrl,
                        "model", model,
                        "hasApiKey", apiKey != null && !apiKey.isBlank() && !"sk-placeholder".equals(apiKey)
                ),
                "timeouts", Map.of(
                        "analyze", 180000,
                        "reanswer", 60000,
                        "similar", 60000
                )
        ));
    }

    @PutMapping
    public ResponseEntity<?> updateSettings(@RequestBody Map<String, Object> body) {
        // In a Spring Boot app, settings are usually managed via application.yml
        // Runtime reconfiguration would require a custom ConfigService
        log.info("Settings update requested (note: restart required for changes)");
        return ResponseEntity.ok(Map.of("message", "Settings noted. Restart required for changes to take effect."));
    }
}
