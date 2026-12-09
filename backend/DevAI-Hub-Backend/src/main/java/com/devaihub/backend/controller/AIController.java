package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ai.AIRequest;
import com.devaihub.backend.dto.ai.AIResponse;
import com.devaihub.backend.services.AIService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    private final AIService aiService;

    public AIController(AIService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/chat")
    public ResponseEntity<AIResponse> chat(
            @Valid @RequestBody AIRequest request
    ) {
        return ResponseEntity.ok(
                aiService.chat(request)
        );
    }
}