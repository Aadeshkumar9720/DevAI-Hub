package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ai.meeting.*;
import com.devaihub.backend.services.AIMeetingAssistantService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        "/api/projects/{projectId}/meetings/{meetingId}/ai"
)
public class AIMeetingAssistantController {

    private final AIMeetingAssistantService meetingService;

    public AIMeetingAssistantController(
            AIMeetingAssistantService meetingService
    ) {

        this.meetingService = meetingService;
    }

    @PutMapping("/transcript")
    public ResponseEntity<MeetingTranscriptResponse> saveTranscript(
            @PathVariable Long projectId,
            @PathVariable Long meetingId,
            @Valid @RequestBody MeetingTranscriptRequest request
    ) {

        return ResponseEntity.ok(
                meetingService.saveTranscript(
                        projectId,
                        meetingId,
                        request
                )
        );
    }

    @GetMapping("/transcript")
    public ResponseEntity<MeetingTranscriptResponse> getTranscript(
            @PathVariable Long projectId,
            @PathVariable Long meetingId
    ) {

        return ResponseEntity.ok(
                meetingService.getTranscript(
                        projectId,
                        meetingId
                )
        );
    }

    @PostMapping("/analyze")
    public ResponseEntity<AIMeetingAnalysisResponse> analyzeMeeting(
            @PathVariable Long projectId,
            @PathVariable Long meetingId,
            @Valid @RequestBody AIMeetingAnalysisRequest request
    ) {

        return ResponseEntity.ok(
                meetingService.analyzeMeeting(
                        projectId,
                        meetingId,
                        request
                )
        );
    }

    @GetMapping("/report")
    public ResponseEntity<AIMeetingAnalysisResponse> getReport(
            @PathVariable Long projectId,
            @PathVariable Long meetingId
    ) {

        return ResponseEntity.ok(
                meetingService.getReport(
                        projectId,
                        meetingId
                )
        );
    }
}