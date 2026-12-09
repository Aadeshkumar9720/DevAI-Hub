package com.devaihub.backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "github_webhook_events",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_github_webhook_delivery",
                        columnNames = "delivery_id"
                )
        }
)
public class GitHubWebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false)
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "project_id",
            nullable = false
    )
    private Project project;

    @Column(
            name = "delivery_id",
            nullable = false,
            unique = true,
            length = 255
    )
    private String deliveryId;

    @Column(
            name = "event_type",
            nullable = false,
            length = 100
    )
    private String eventType;

    @Column(length = 100)
    private String action;

    @Column(
            name = "repository_full_name",
            nullable = false,
            length = 500
    )
    private String repositoryFullName;

    @Column(
            nullable = false
    )
    private LocalDateTime receivedAt;

    private LocalDateTime processedAt;

    @Column(
            nullable = false
    )
    private Boolean processed = false;

    @Column(
            length = 2000
    )
    private String processingMessage;
    @Lob
    @Column(name = "payload")
    private String payload;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount = 0;

    @Column(name = "last_retry_at")
    private LocalDateTime lastRetryAt;

    @PrePersist
    protected void onCreate() {
        if (receivedAt == null) {
            receivedAt = LocalDateTime.now();
        }

        if (processed == null) {
            processed = false;
        }

        if (retryCount == null) {
            retryCount = 0;
        }
    }

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public String getDeliveryId() {
        return deliveryId;
    }

    public void setDeliveryId(String deliveryId) {
        this.deliveryId = deliveryId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getRepositoryFullName() {
        return repositoryFullName;
    }

    public void setRepositoryFullName(
            String repositoryFullName
    ) {
        this.repositoryFullName =
                repositoryFullName;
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
    public void setProcessedAt(
            LocalDateTime processedAt
    ) {
        this.processedAt = processedAt;
    }
    public void setProcessed(Boolean processed) {
        this.processed = processed;
    }

    public String getProcessingMessage() {
        return processingMessage;
    }

    public void setProcessingMessage(
            String processingMessage
    ) {
        this.processingMessage =
                processingMessage;

    }
    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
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
    public Long getVersion() {
        return version;
    }
}
