package com.devaihub.backend.dto;

import com.devaihub.backend.entity.Sprint.SprintStatus;

import jakarta.validation.constraints.NotNull;

public class UpdateSprintStatusRequest {

    @NotNull(message = "Sprint status is required")
    private SprintStatus status;

    public SprintStatus getStatus() {
        return status;
    }

    public void setStatus(SprintStatus status) {
        this.status = status;
    }
}