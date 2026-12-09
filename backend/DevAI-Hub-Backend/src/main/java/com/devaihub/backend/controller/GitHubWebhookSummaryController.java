package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubWebhookSummaryResponse;
import com.devaihub.backend.services.GitHubWebhookSummaryService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/github/projects")
public class GitHubWebhookSummaryController {

    private final GitHubWebhookSummaryService
            webhookSummaryService;

    public GitHubWebhookSummaryController(
            GitHubWebhookSummaryService webhookSummaryService
    ) {
        this.webhookSummaryService =
                webhookSummaryService;
    }

    @GetMapping("/{projectId}/webhook-summary")
    public ResponseEntity<GitHubWebhookSummaryResponse>
    getProjectWebhookSummary(
            @PathVariable Long projectId
    ) {

        return ResponseEntity.ok(
                webhookSummaryService
                        .getProjectWebhookSummary(
                                projectId
                        )
        );
    }
}