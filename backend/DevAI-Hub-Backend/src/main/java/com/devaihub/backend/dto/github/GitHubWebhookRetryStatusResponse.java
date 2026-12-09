package com.devaihub.backend.dto.github;

import java.time.LocalDateTime;

public class GitHubWebhookRetryStatusResponse {

    private Long eventId;
    private Integer retryCount;
    private Integer maxRetryAttempts;
    private Integer remainingRetries;
    private Boolean canRetry;
    private LocalDateTime lastRetryAt;
    private Boolean processed;

    public GitHubWebhookRetryStatusResponse() {
    }

    public GitHubWebhookRetryStatusResponse(
            Long eventId,
            Integer retryCount,
            Integer maxRetryAttempts,
            Integer remainingRetries,
            Boolean canRetry,
            LocalDateTime lastRetryAt,
            Boolean processed
    ) {
        this.eventId = eventId;
        this.retryCount = retryCount;
        this.maxRetryAttempts = maxRetryAttempts;
        this.remainingRetries = remainingRetries;
        this.canRetry = canRetry;
        this.lastRetryAt = lastRetryAt;
        this.processed = processed;
    }

    public Long getEventId() {
        return eventId;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public Integer getMaxRetryAttempts() {
        return maxRetryAttempts;
    }

    public Integer getRemainingRetries() {
        return remainingRetries;
    }

    public Boolean getCanRetry() {
        return canRetry;
    }

    public LocalDateTime getLastRetryAt() {
        return lastRetryAt;
    }

    public Boolean getProcessed() {
        return processed;
    }
}