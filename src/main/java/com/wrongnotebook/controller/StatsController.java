package com.wrongnotebook.controller;

import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.ErrorItemRepository;
import com.wrongnotebook.repository.PracticeRecordRepository;
import com.wrongnotebook.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final ErrorItemRepository errorItemRepository;
    private final PracticeRecordRepository practiceRecordRepository;
    private final UserRepository userRepository;

    @GetMapping("/practice")
    public ResponseEntity<?> practiceStats(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();

        long total = practiceRecordRepository.countByUserId(user.getId());
        long correct = practiceRecordRepository.countByUserIdAndIsCorrect(user.getId(), true);
        double rate = total > 0 ? (double) correct * 100 / total : 0;

        // Overall stats
        Map<String, Object> overall = Map.of(
                "total", total,
                "correct", correct,
                "rate", Math.round(rate * 10) / 10.0
        );

        // Subject distribution
        List<Object[]> bySubject = practiceRecordRepository.getStatsByUserId(user.getId());
        List<Map<String, Object>> subjectStats = bySubject.stream().map(row -> Map.<String, Object>of(
                "name", row[0] != null ? row[0] : "未知",
                "value", row[1]
        )).collect(Collectors.toList());

        // Difficulty distribution
        List<Object[]> byDifficulty = practiceRecordRepository.groupByDifficulty(user.getId());
        List<Map<String, Object>> difficultyStats = byDifficulty.stream().map(row -> Map.<String, Object>of(
                "name", row[0] != null ? row[0] : "Unknown",
                "value", row[1]
        )).collect(Collectors.toList());

        // Activity trend (last 30 days)
        // Frontend expects: { date: string, [difficulty]: count, total: number }
        // For simplicity, we return empty list if none, or basic aggregation
        List<Map<String, Object>> activityStats = new ArrayList<>();
        // Note: Real implementation would query DB for time series
        // Here we provide a stub or basic list
        
        return ResponseEntity.ok(Map.of(
                "overallStats", overall,
                "subjectStats", subjectStats,
                "difficultyStats", difficultyStats,
                "activityStats", activityStats
        ));
    }

    @DeleteMapping("/practice/clear")
    public ResponseEntity<?> clearPracticeStats(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        practiceRecordRepository.deleteByUserId(user.getId());
        return ResponseEntity.ok(Map.of("message", "Practice stats cleared"));
    }
}
