package com.devaihub.backend.dto.github;

import java.time.LocalDateTime;

public class GitHubWebhookEventResponse {

    private Long id;
    private String deliveryId;
    private String eventType;
    private String action;
    private String repositoryFullName;
    private LocalDateTime receivedAt;
    private LocalDateTime processedAt;
    private Boolean processed;
    private String processingMessage;
    private Integer retryCount;
    private LocalDateTime lastRetryAt;

    public GitHubWebhookEventResponse() {
    }

    public GitHubWebhookEventResponse(
            Long id,
            String deliveryId,
            String eventType,
            String action,
            String repositoryFullName,
            LocalDateTime receivedAt,
            LocalDateTime processedAt,
            Boolean processed,
            String processingMessage,
            Integer retryCount,
            LocalDateTime lastRetryAt
    ) {
        this.id = id;
        this.deliveryId = deliveryId;
        this.eventType = eventType;
        this.action = action;
        this.repositoryFullName = repositoryFullName;
        this.receivedAt = receivedAt;
        this.processedAt = processedAt;
        this.processed = processed;
        this.processingMessage = processingMessage;
        this.retryCount = retryCount;
        this.lastRetryAt = lastRetryAt;
    }
    public Long getId() {
        return id;
    }

    public String getDeliveryId() {
        return deliveryId;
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

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public Boolean getProcessed() {
        return processed;
    }

    public String getProcessingMessage() {
        return processingMessage;
    }
    public Integer getRetryCount() {
        return retryCount;
    }

    public LocalDateTime getLastRetryAt() {
        return lastRetryAt;
    }
    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public void setLastRetryAt(LocalDateTime lastRetryAt) {
        this.lastRetryAt = lastRetryAt;
    }
}