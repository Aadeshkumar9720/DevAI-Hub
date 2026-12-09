package com.devaihub.backend.dto;

import com.devaihub.backend.entity.ChatParticipant;

import java.time.LocalDateTime;

public class ChatParticipantResponse {

    private Long id;
    private Long userId;
    private String userName;
    private String userEmail;
    private LocalDateTime joinedAt;

    public ChatParticipantResponse(
            ChatParticipant participant
    ) {
        this.id = participant.getId();
        this.userId = participant.getUser().getId();
        this.userName = participant.getUser().getName();
        this.userEmail = participant.getUser().getEmail();
        this.joinedAt = participant.getJoinedAt();
    }

    public Long getId() {
        return id;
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

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}