package com.devaihub.backend.dto;

import jakarta.validation.constraints.NotNull;

public class CreateDirectConversationRequest {

    @NotNull(message = "Target user ID is required")
    private Long targetUserId;

    public CreateDirectConversationRequest() {
    }

    public Long getTargetUserId() {
        return targetUserId;
    }

    public void setTargetUserId(Long targetUserId) {
        this.targetUserId = targetUserId;
    }
}