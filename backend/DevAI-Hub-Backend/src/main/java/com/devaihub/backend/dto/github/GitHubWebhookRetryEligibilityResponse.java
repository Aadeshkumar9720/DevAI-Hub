package com.devaihub.backend.dto.github;

public class GitHubWebhookRetryEligibilityResponse {

    private Long eventId;
    private Boolean eligible;
    private String reason;
    private Integer retryCount;
    private Integer maxRetryAttempts;
    private Integer remainingRetries;
    private Boolean payloadAvailable;

    public GitHubWebhookRetryEligibilityResponse() {
    }

    public GitHubWebhookRetryEligibilityResponse(
            Long eventId,
            Boolean eligible,
            String reason,
            Integer retryCount,
            Integer maxRetryAttempts,
            Integer remainingRetries,
            Boolean payloadAvailable
    ) {
        this.eventId = eventId;
        this.eligible = eligible;
        this.reason = reason;
        this.retryCount = retryCount;
        this.maxRetryAttempts = maxRetryAttempts;
        this.remainingRetries = remainingRetries;
        this.payloadAvailable = payloadAvailable;
    }

    public Long getEventId() {
        return eventId;
    }

    public Boolean getEligible() {
        return eligible;
    }

    public String getReason() {
        return reason;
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
}