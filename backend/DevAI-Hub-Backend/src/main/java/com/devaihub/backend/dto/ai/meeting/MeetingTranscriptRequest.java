package com.devaihub.backend.dto.ai.meeting;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MeetingTranscriptRequest(

        @NotBlank(message = "Meeting transcript is required.")
        @Size(
                max = 30000,
                message = "Transcript cannot exceed 30000 characters."
        )
        String transcript

) {
}