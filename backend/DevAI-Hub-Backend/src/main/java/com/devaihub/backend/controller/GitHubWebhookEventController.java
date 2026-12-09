package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubWebhookEventResponse;
import com.devaihub.backend.dto.github.GitHubWebhookRetryStatusResponse;
import com.devaihub.backend.services.GitHubWebhookEventDetailService;
import com.devaihub.backend.services.GitHubWebhookEventHistoryService;
import com.devaihub.backend.services.GitHubWebhookEventRetryService;
import com.devaihub.backend.services.GitHubWebhookRetryStatusService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.devaihub.backend.dto.github.GitHubWebhookRetryHistoryResponse;
import com.devaihub.backend.services.GitHubWebhookRetryHistoryService;

import java.util.List;

import com.devaihub.backend.dto.github.GitHubWebhookRetrySummaryResponse;
import com.devaihub.backend.services.GitHubWebhookRetrySummaryService;

import com.devaihub.backend.dto.github.GitHubWebhookRetryEligibilityResponse;
import com.devaihub.backend.services.GitHubWebhookRetryEligibilityService;

import com.devaihub.backend.dto.github.GitHubWebhookRetryPreviewResponse;
import com.devaihub.backend.services.GitHubWebhookRetryPreviewService;

@RestController
@RequestMapping("/api/github/projects")
public class GitHubWebhookEventController {

    private final GitHubWebhookEventHistoryService
            webhookEventHistoryService;

    private final GitHubWebhookEventDetailService
            webhookEventDetailService;

    private final GitHubWebhookEventRetryService
            webhookEventRetryService;

    private final GitHubWebhookRetryStatusService
            webhookRetryStatusService;
    private final GitHubWebhookRetryHistoryService webhookRetryHistoryService;

    private final GitHubWebhookRetrySummaryService webhookRetrySummaryService;

    private final GitHubWebhookRetryEligibilityService
            webhookRetryEligibilityService;
    private final GitHubWebhookRetryPreviewService
            webhookRetryPreviewService;

    public GitHubWebhookEventController(
            GitHubWebhookEventHistoryService webhookEventHistoryService,
            GitHubWebhookEventDetailService webhookEventDetailService,
            GitHubWebhookEventRetryService webhookEventRetryService,
            GitHubWebhookRetryStatusService webhookRetryStatusService,
            GitHubWebhookRetryHistoryService webhookRetryHistoryService,
            GitHubWebhookRetrySummaryService webhookRetrySummaryService,
            GitHubWebhookRetryEligibilityService
                    webhookRetryEligibilityService,
            GitHubWebhookRetryPreviewService
                    webhookRetryPreviewService
    ) {
        this.webhookEventHistoryService =
                webhookEventHistoryService;

        this.webhookEventDetailService =
                webhookEventDetailService;

        this.webhookEventRetryService =
                webhookEventRetryService;

        this.webhookRetryStatusService =
                webhookRetryStatusService;
        this.webhookRetryHistoryService =
                webhookRetryHistoryService;
        this.webhookRetrySummaryService =
                webhookRetrySummaryService;
        this.webhookRetryEligibilityService =
                webhookRetryEligibilityService;
        this.webhookRetryPreviewService =
                webhookRetryPreviewService;
    }

    @GetMapping("/{projectId}/webhook-events")
    public ResponseEntity<Page<GitHubWebhookEventResponse>>
    getProjectWebhookEvents(

            @PathVariable Long projectId,

            @RequestParam(required = false)
            String eventType,

            @RequestParam(required = false)
            Boolean processed,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size
    ) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page must be greater than or equal to 0"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }

        Pageable pageable =
                PageRequest.of(
                        page,
                        size,
                        Sort.by(
                                Sort.Direction.DESC,
                                "receivedAt"
                        )
                );

        return ResponseEntity.ok(
                webhookEventHistoryService
                        .getProjectWebhookEvents(
                                projectId,
                                eventType,
                                processed,
                                pageable
                        )
        );
    }

    @GetMapping("/{projectId}/webhook-events/{eventId}")
    public ResponseEntity<GitHubWebhookEventResponse>
    getWebhookEvent(
            @PathVariable Long projectId,
            @PathVariable Long eventId
    ) {

        return ResponseEntity.ok(
                webhookEventDetailService
                        .getWebhookEvent(
                                projectId,
                                eventId
                        )
        );
    }

    @PostMapping("/{projectId}/webhook-events/{eventId}/retry")
    public ResponseEntity<GitHubWebhookEventResponse>
    retryWebhookEvent(
            @PathVariable Long projectId,
            @PathVariable Long eventId
    ) {

        return ResponseEntity.ok(
                webhookEventRetryService
                        .retryWebhookEvent(
                                projectId,
                                eventId
                        )
        );
    }

    @GetMapping(
            "/{projectId}/webhook-events/{eventId}/retry-status"
    )
    public ResponseEntity<GitHubWebhookRetryStatusResponse>
    getRetryStatus(
            @PathVariable Long projectId,
            @PathVariable Long eventId
    ) {

        return ResponseEntity.ok(
                webhookRetryStatusService
                        .getRetryStatus(
                                projectId,
                                eventId
                        )
        );
    }
    @GetMapping(
            "/{projectId}/webhook-events/{eventId}/retry-history"
    )
    public ResponseEntity<List<GitHubWebhookRetryHistoryResponse>>
    getRetryHistory(
            @PathVariable Long projectId,
            @PathVariable Long eventId
    ) {

        return ResponseEntity.ok(
                webhookRetryHistoryService
                        .getRetryHistory(
                                projectId,
                                eventId
                        )
        );
    }
    @GetMapping(
            "/{projectId}/webhook-events/{eventId}/retry-summary"
    )
    public ResponseEntity<GitHubWebhookRetrySummaryResponse>
    getRetrySummary(
            @PathVariable Long projectId,
            @PathVariable Long eventId
    ) {

        return ResponseEntity.ok(
                webhookRetrySummaryService
                        .getRetrySummary(
                                projectId,
                                eventId
                        )
        );
    }
    @GetMapping(
            "/{projectId}/webhook-events/{eventId}/retry-eligibility"
    )
    public ResponseEntity<GitHubWebhookRetryEligibilityResponse>
    getRetryEligibility(
            @PathVariable Long projectId,
            @PathVariable Long eventId
    ) {

        return ResponseEntity.ok(
                webhookRetryEligibilityService
                        .getRetryEligibility(
                                projectId,
                                eventId
                        )
        );
    }
    @GetMapping(
            "/{projectId}/webhook-events/{eventId}/retry-preview"
    )
    public ResponseEntity<GitHubWebhookRetryPreviewResponse>
    getRetryPreview(
            @PathVariable Long projectId,
            @PathVariable Long eventId
    ) {

        return ResponseEntity.ok(
                webhookRetryPreviewService
                        .getRetryPreview(
                                projectId,
                                eventId
                        )
        );
    }
}