package com.devaihub.backend.controller;

import com.devaihub.backend.dto.CreateMeetingRequest;
import com.devaihub.backend.dto.MeetingResponse;
import com.devaihub.backend.entity.Meeting;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.MeetingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/meetings")
public class MeetingController {

    private final MeetingService meetingService;
    private final UserRepository userRepository;

    public MeetingController(
            MeetingService meetingService,
            UserRepository userRepository
    ) {
        this.meetingService = meetingService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<MeetingResponse> createMeeting(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateMeetingRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        Meeting meeting = meetingService.createMeeting(
                projectId,
                request.getTitle(),
                request.getDescription(),
                request.getScheduledAt(),
                currentUser
        );

        return ResponseEntity.ok(
                new MeetingResponse(meeting)
        );
    }

    @GetMapping
    public ResponseEntity<List<MeetingResponse>> getProjectMeetings(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        List<Meeting> meetings =
                meetingService.getProjectMeetings(
                        projectId,
                        currentUser
                );

        return ResponseEntity.ok(
                meetings.stream()
                        .map(MeetingResponse::new)
                        .toList()
        );
    }
    @PostMapping("/{meetingId}/start")
    public ResponseEntity<MeetingResponse> startMeeting(
            @PathVariable Long projectId,
            @PathVariable Long meetingId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        Meeting meeting = meetingService.startMeeting(
                projectId,
                meetingId,
                currentUser
        );

        return ResponseEntity.ok(
                new MeetingResponse(meeting)
        );
    }
    @PostMapping("/{meetingId}/end")
    public ResponseEntity<MeetingResponse> endMeeting(
            @PathVariable Long projectId,
            @PathVariable Long meetingId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        Meeting meeting = meetingService.endMeeting(
                projectId,
                meetingId,
                currentUser
        );

        return ResponseEntity.ok(
                new MeetingResponse(meeting)
        );
    }
    @PostMapping("/{meetingId}/cancel")
    public ResponseEntity<MeetingResponse> cancelMeeting(
            @PathVariable Long projectId,
            @PathVariable Long meetingId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        Meeting meeting = meetingService.cancelMeeting(
                projectId,
                meetingId,
                currentUser
        );

        return ResponseEntity.ok(
                new MeetingResponse(meeting)
        );
    }
    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );
    }
}