package com.devaihub.backend.security;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ChatParticipantRepository;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.MeetingService;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final ChatParticipantRepository chatParticipantRepository;
    private final UserRepository userRepository;
    private final MeetingService meetingService;

    public WebSocketAuthInterceptor(
            JwtService jwtService,
            UserDetailsService userDetailsService,
            ChatParticipantRepository chatParticipantRepository,
            UserRepository userRepository,
            MeetingService meetingService
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.chatParticipantRepository = chatParticipantRepository;
        this.userRepository = userRepository;
        this.meetingService = meetingService;
    }

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel
    ) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {

            String authorizationHeader =
                    accessor.getFirstNativeHeader("Authorization");

            if (authorizationHeader != null) {
                authorizationHeader =
                        authorizationHeader.trim();
            }

            if (authorizationHeader == null
                    || !authorizationHeader.startsWith("Bearer ")) {

                throw new IllegalArgumentException(
                        "Missing or invalid Authorization header"
                );
            }

            String token =
                    authorizationHeader.substring(7);

            String username =
                    jwtService.extractUsername(token);

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(username);

            if (!jwtService.isTokenValid(
                    token,
                    userDetails
            )) {

                throw new IllegalArgumentException(
                        "Invalid or expired JWT token"
                );
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            accessor.setUser(authentication);
        }
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {

            String destination = accessor.getDestination();

            if (destination != null
                    && destination.startsWith("/topic/chat/")) {

                String conversationIdText =
                        destination.substring("/topic/chat/".length());

                Long conversationId;

                try {
                    conversationId = Long.parseLong(
                            conversationIdText
                    );
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Invalid chat conversation ID"
                    );
                }

                if (accessor.getUser() == null) {
                    throw new IllegalArgumentException(
                            "WebSocket user is not authenticated"
                    );
                }

                User currentUser =
                        userRepository.findByEmail(
                                accessor.getUser().getName()
                        ).orElseThrow(() ->
                                new IllegalArgumentException(
                                        "WebSocket user not found"
                                )
                        );

                boolean isParticipant =
                        chatParticipantRepository
                                .existsByConversationIdAndUserId(
                                        conversationId,
                                        currentUser.getId()
                                );

                if (!isParticipant) {
                    throw new IllegalArgumentException(
                            "User is not a participant of this conversation"
                    );
                }

            }
            if (destination != null
                    && destination.startsWith("/topic/projects/")
                    && destination.contains("/meeting/")
                    && destination.endsWith("/signal")) {

                String path = destination.substring("/topic/projects/".length());

                String[] parts = path.split("/");

                if (parts.length != 4
                        || !"meeting".equals(parts[1])
                        || !"signal".equals(parts[3])) {

                    throw new IllegalArgumentException(
                            "Invalid meeting signal destination"
                    );
                }

                Long projectId;
                Long meetingId;

                try {
                    projectId = Long.parseLong(parts[0]);
                    meetingId = Long.parseLong(parts[2]);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Invalid project or meeting ID"
                    );
                }

                if (accessor.getUser() == null) {
                    throw new IllegalArgumentException(
                            "WebSocket user is not authenticated"
                    );
                }

                User currentUser =
                        userRepository.findByEmail(
                                accessor.getUser().getName()
                        ).orElseThrow(() ->
                                new IllegalArgumentException(
                                        "WebSocket user not found"
                                )
                        );

                meetingService.verifyMeetingParticipant(
                        projectId,
                        meetingId,
                        currentUser
                );
            }
        }
        return message;
    }
}