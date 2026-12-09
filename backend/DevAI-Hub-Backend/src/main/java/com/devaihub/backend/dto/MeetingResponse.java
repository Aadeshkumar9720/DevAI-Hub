package com.devaihub.backend.dto;

import com.devaihub.backend.entity.Meeting;

import java.time.LocalDateTime;

public class MeetingResponse {

    private Long id;
    private Long projectId;
    private String title;
    private String description;
    private Meeting.MeetingStatus status;
    private LocalDateTime scheduledAt;
    private LocalDateTime createdAt;

    public MeetingResponse(Meeting meeting) {
        this.id = meeting.getId();
        this.projectId = meeting.getProject().getId();
        this.title = meeting.getTitle();
        this.description = meeting.getDescription();
        this.status = meeting.getStatus();
        this.scheduledAt = meeting.getScheduledAt();
        this.createdAt = meeting.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Meeting.MeetingStatus getStatus() {
        return status;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}