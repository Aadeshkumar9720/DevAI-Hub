package com.devaihub.backend.dto.github;

import java.time.LocalDateTime;

public class GitHubWebhookRetrySummaryResponse {

    private Long eventId;
    private Integer totalAttempts;
    private Integer successfulAttempts;
    private Integer failedAttempts;
    private LocalDateTime lastAttemptAt;
    private Boolean hasFailures;

    public GitHubWebhookRetrySummaryResponse() {
    }

    public GitHubWebhookRetrySummaryResponse(
            Long eventId,
            Integer totalAttempts,
            Integer successfulAttempts,
            Integer failedAttempts,
            LocalDateTime lastAttemptAt,
            Boolean hasFailures
    ) {
        this.eventId = eventId;
        this.totalAttempts = totalAttempts;
        this.successfulAttempts = successfulAttempts;
        this.failedAttempts = failedAttempts;
        this.lastAttemptAt = lastAttemptAt;
        this.hasFailures = hasFailures;
    }

    public Long getEventId() {
        return eventId;
    }

    public Integer getTotalAttempts() {
        return totalAttempts;
    }

    public Integer getSuccessfulAttempts() {
        return successfulAttempts;
    }

    public Integer getFailedAttempts() {
        return failedAttempts;
    }

    public LocalDateTime getLastAttemptAt() {
        return lastAttemptAt;
    }

    public Boolean getHasFailures() {
        return hasFailures;
    }
}