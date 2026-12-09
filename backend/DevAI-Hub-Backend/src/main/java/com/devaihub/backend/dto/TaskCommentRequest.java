package com.devaihub.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TaskCommentRequest {

    @NotBlank(message = "Comment content is required")
    @Size(
            max = 3000,
            message = "Comment cannot exceed 3000 characters"
    )
    private String content;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}