package com.devaihub.backend.dto.ai.meeting;

import java.time.LocalDateTime;

public record MeetingTranscriptResponse(

        Long projectId,
        Long meetingId,
        String meetingTitle,
        String transcript,
        boolean reportAvailable,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime analyzedAt

) {
}