package com.wrongnotebook.controller;

import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.ErrorItemRepository;
import com.wrongnotebook.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final ErrorItemRepository errorItemRepository;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> getAnalytics(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();

        long totalErrors = errorItemRepository.countByUserId(user.getId());
        long masteredCount = errorItemRepository.countByUserIdAndMasteryLevel(user.getId(), 2);
        double masteryRate = totalErrors > 0 ? (double) masteredCount * 100 / totalErrors : 0;

        // Subject stats
        List<Object[]> subjectData = errorItemRepository.countByUserIdGroupBySubject(user.getId());
        List<Map<String, Object>> subjectStats = subjectData.stream().map(row -> Map.<String, Object>of(
                "name", row[0] != null ? row[0] : "未知",
                "value", row[1]
        )).collect(Collectors.toList());

        // Activity data (last 7 days by default, or monthly trend)
        // Frontend expects: activityData: { date: string; count: number }[]
        // We'll simulate monthly or daily trend based on created_at
        List<Object[]> timelineData = errorItemRepository.countByUserIdGroupByDate(user.getId());
        List<Map<String, Object>> activityData = timelineData.stream().map(row -> Map.<String, Object>of(
                "date", row[0].toString(),
                "count", row[1]
        )).collect(Collectors.toList());

        // If timeline is empty, provide some empty nodes for the chart
        if (activityData.isEmpty()) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");
            for (int i = 6; i >= 0; i--) {
                activityData.add(Map.of(
                        "date", LocalDateTime.now().minusDays(i).format(formatter),
                        "count", 0
                ));
            }
        }

        return ResponseEntity.ok(Map.of(
                "totalErrors", totalErrors,
                "masteredCount", masteredCount,
                "masteryRate", Math.round(masteryRate * 10) / 10.0,
                "subjectStats", subjectStats,
                "activityData", activityData
        ));
    }
}
