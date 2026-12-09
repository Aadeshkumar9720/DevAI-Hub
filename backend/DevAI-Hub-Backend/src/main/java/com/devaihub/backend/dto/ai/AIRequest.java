
package com.devaihub.backend.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public class AIRequest {

    @NotBlank(message = "Message cannot be empty")
    private String message;

    @Positive(message = "Project ID must be positive")
    private Long projectId;

    public AIRequest() {
    }

    public AIRequest(String message) {
        this.message = message;
    }

    public AIRequest(String message, Long projectId) {
        this.message = message;
        this.projectId = projectId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }
}
