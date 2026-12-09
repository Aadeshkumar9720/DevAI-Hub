package com.devaihub.backend.dto;

import com.devaihub.backend.entity.ActivityLog;

import java.time.LocalDateTime;

public class ActivityLogResponse {

    private Long id;
    private Long projectId;

    private Long userId;
    private String userName;
    private String userEmail;

    private String action;
    private String entityType;
    private Long entityId;

    private String description;
    private boolean successful;

    private LocalDateTime createdAt;

    public ActivityLogResponse(ActivityLog activityLog) {

        this.id = activityLog.getId();

        this.projectId =
                activityLog.getProject().getId();

        this.userId =
                activityLog.getUser().getId();

        this.userName =
                activityLog.getUser().getName();

        this.userEmail =
                activityLog.getUser().getEmail();

        this.action =
                activityLog.getAction();

        this.entityType =
                activityLog.getEntityType();

        this.entityId =
                activityLog.getEntityId();

        this.description =
                activityLog.getDescription();

        this.successful =
                activityLog.isSuccessful();

        this.createdAt =
                activityLog.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public String getAction() {
        return action;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public String getDescription() {
        return description;
    }

    public boolean isSuccessful() {
        return successful;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}