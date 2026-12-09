package com.devaihub.backend.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class CreateMeetingRequest {

    @NotBlank(message = "Meeting title is required")
    @Size(max = 150, message = "Meeting title cannot exceed 150 characters")
    private String title;

    @Size(max = 1000, message = "Meeting description cannot exceed 1000 characters")
    private String description;

    @NotNull(message = "Meeting scheduled time is required")
    @Future(message = "Meeting scheduled time must be in the future")
    private LocalDateTime scheduledAt;

    public CreateMeetingRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }
}