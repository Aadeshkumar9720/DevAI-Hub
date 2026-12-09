package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ChatMessageResponse;
import com.devaihub.backend.dto.ChatWebSocketMessageRequest;
import com.devaihub.backend.entity.ChatMessage;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ChatService;
import jakarta.validation.Valid;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
public class ChatWebSocketController {

    private final ChatService chatService;
    private final UserRepository userRepository;

    public ChatWebSocketController(
            ChatService chatService,
            UserRepository userRepository
    ) {
        this.chatService = chatService;
        this.userRepository = userRepository;
    }

    @MessageMapping("/chat/{conversationId}")
    @SendTo("/topic/chat/{conversationId}")
    public ChatMessageResponse sendMessage(
            @DestinationVariable Long conversationId,
            @Valid ChatWebSocketMessageRequest request,
            Authentication authentication
    ) {

        User currentUser = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );

        ChatMessage message = chatService.sendMessage(
                conversationId,
                request.getContent(),
                currentUser
        );

        boolean read =
                chatService.isMessageReadByUser(
                        message,
                        currentUser
                );

        return new ChatMessageResponse(
                message,
                read
        );
    }
}