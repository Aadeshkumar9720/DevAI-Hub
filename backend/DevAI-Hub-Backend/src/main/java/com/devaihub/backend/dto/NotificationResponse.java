package com.devaihub.backend.dto;

import com.devaihub.backend.entity.Notification;

import java.time.LocalDateTime;

public class NotificationResponse {

    private Long id;

    private Long userId;

    private Long projectId;

    private String type;

    private String title;

    private String message;

    private boolean read;

    private String entityType;

    private Long entityId;

    private LocalDateTime createdAt;

    public NotificationResponse(Notification notification) {

        this.id = notification.getId();

        this.userId = notification.getUser().getId();

        if (notification.getProject() != null) {
            this.projectId = notification.getProject().getId();
        }

        this.type = notification.getType().name();

        this.title = notification.getTitle();

        this.message = notification.getMessage();

        this.read = notification.isRead();

        this.entityType = notification.getEntityType();

        this.entityId = notification.getEntityId();

        this.createdAt = notification.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getProjectId() {
        return projectId;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRead() {
        return read;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}