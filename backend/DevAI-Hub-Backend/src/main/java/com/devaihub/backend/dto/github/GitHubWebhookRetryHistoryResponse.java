package com.devaihub.backend.dto.github;

import java.time.LocalDateTime;

public class GitHubWebhookRetryHistoryResponse {

    private Integer attempt;
    private Boolean successful;
    private String description;
    private LocalDateTime createdAt;

    public GitHubWebhookRetryHistoryResponse() {
    }

    public GitHubWebhookRetryHistoryResponse(
            Integer attempt,
            Boolean successful,
            String description,
            LocalDateTime createdAt
    ) {
        this.attempt = attempt;
        this.successful = successful;
        this.description = description;
        this.createdAt = createdAt;
    }

    public Integer getAttempt() {
        return attempt;
    }

    public Boolean getSuccessful() {
        return successful;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}