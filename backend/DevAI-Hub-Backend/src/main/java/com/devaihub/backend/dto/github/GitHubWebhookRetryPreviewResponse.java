package com.devaihub.backend.dto.github;

public class GitHubWebhookRetryPreviewResponse {

    private Long eventId;
    private String eventType;
    private String action;
    private String repositoryFullName;
    private Integer retryCount;
    private Integer maxRetryAttempts;
    private Integer remainingRetries;
    private Boolean payloadAvailable;
    private Boolean eligible;

    public GitHubWebhookRetryPreviewResponse() {
    }

    public GitHubWebhookRetryPreviewResponse(
            Long eventId,
            String eventType,
            String action,
            String repositoryFullName,
            Integer retryCount,
            Integer maxRetryAttempts,
            Integer remainingRetries,
            Boolean payloadAvailable,
            Boolean eligible
    ) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.action = action;
        this.repositoryFullName = repositoryFullName;
        this.retryCount = retryCount;
        this.maxRetryAttempts = maxRetryAttempts;
        this.remainingRetries = remainingRetries;
        this.payloadAvailable = payloadAvailable;
        this.eligible = eligible;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getAction() {
        return action;
    }

    public String getRepositoryFullName() {
        return repositoryFullName;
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

    public Boolean getPayloadAvailable() {
        return payloadAvailable;
    }

    public Boolean getEligible() {
        return eligible;
    }
}