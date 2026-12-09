package com.devaihub.backend.controller;

import com.devaihub.backend.dto.WebRTCSignalRequest;
import com.devaihub.backend.dto.WebRTCSignalResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.MeetingService;
import jakarta.validation.Valid;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
public class WebRTCSignalingController {

    private final MeetingService meetingService;
    private final UserRepository userRepository;

    public WebRTCSignalingController(
            MeetingService meetingService,
            UserRepository userRepository
    ) {
        this.meetingService = meetingService;
        this.userRepository = userRepository;
    }

    @MessageMapping("/projects/{projectId}/meeting/{meetingId}/signal")
    @SendTo("/topic/projects/{projectId}/meeting/{meetingId}/signal")
    public WebRTCSignalResponse sendSignal(
            @DestinationVariable Long projectId,
            @DestinationVariable Long meetingId,
            @Valid WebRTCSignalRequest request,
            Authentication authentication
    ) {
        User currentUser = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );

        /*
         * The project ID is required for authorization.
         * It will be supplied through the WebSocket destination
         * in the next step.
         */
        meetingService.verifyMeetingParticipant(
                projectId,
                meetingId,
                currentUser
        );

        return new WebRTCSignalResponse(
                meetingId,
                currentUser.getId(),
                currentUser.getName(),
                request.getType(),
                request.getData()
        );
    }
}