package com.wrongnotebook.controller;

import com.wrongnotebook.entity.User;
import com.wrongnotebook.repository.UserRepository;
import com.wrongnotebook.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 智能问答 Controller（作业增量功能）
 *
 * 支持学生通过自然语言提问，例如：
 * - "帮我找找关于二次函数的错题"
 * - "这道三角函数的题我不太懂，能讲讲吗？"
 *
 * 系统结合：
 * 1. 历史会话记忆（知道刚才聊了什么）
 * 2. 向量检索（从错题本中找相似题）
 * 来回答问题。
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final ChatService chatService;
    private final UserRepository userRepository;

    /**
     * POST /api/chat
     *
     * Request Body:
     * {
     *   "message": "帮我找找关于二次函数的错题",
     *   "sessionId": "session-123" (可选，不传则使用 default)
     * }
     *
     * Response:
     * {
     *   "reply": "我在你的错题本中找到了以下与二次函数相关的错题...",
     *   "references": [
     *     { "content": "题目摘要...", "subject": "数学", "errorItemId": "xxx", "score": 0.85 }
     *   ],
     *   "sessionId": "session-123"
     * }
     */
    @PostMapping
    public ResponseEntity<?> chat(@RequestBody Map<String, String> body,
                                   @AuthenticationPrincipal UserDetails userDetails) {
        String message = body.get("message");
        String sessionId = body.getOrDefault("sessionId", "default");

        if (message == null || message.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Message is required"));
        }

        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();

        log.info("💬 Chat API called by user: {}", user.getEmail());
        Map<String, Object> result = chatService.chat(message, sessionId, user.getId());

        return ResponseEntity.ok(result);
    }
}
