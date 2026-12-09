package com.devaihub.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SendChatMessageRequest {

    @NotBlank(message = "Message content is required")
    @Size(
            max = 5000,
            message = "Message cannot exceed 5000 characters"
    )
    private String content;

    public SendChatMessageRequest() {
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}