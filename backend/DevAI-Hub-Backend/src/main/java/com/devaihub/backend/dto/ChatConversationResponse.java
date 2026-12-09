package com.devaihub.backend.dto;

import com.devaihub.backend.entity.ChatConversation;

import java.time.LocalDateTime;

public class ChatConversationResponse {

    private Long id;
    private Long projectId;
    private String name;
    private ChatConversation.ConversationType type;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ChatConversationResponse(
            ChatConversation conversation
    ) {
        this.id = conversation.getId();

        if (conversation.getProject() != null) {
            this.projectId =
                    conversation.getProject().getId();
        }

        this.name = conversation.getName();
        this.type = conversation.getType();
        this.createdAt = conversation.getCreatedAt();
        this.updatedAt = conversation.getUpdatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public String getName() {
        return name;
    }

    public ChatConversation.ConversationType getType() {
        return type;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}