package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ChatConversationResponse;
import com.devaihub.backend.dto.ChatMessageResponse;
import com.devaihub.backend.dto.ChatParticipantResponse;
import com.devaihub.backend.entity.ChatConversation;
import com.devaihub.backend.entity.ChatParticipant;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.devaihub.backend.dto.SendChatMessageRequest;
import com.devaihub.backend.entity.ChatMessage;
import jakarta.validation.Valid;
import com.devaihub.backend.dto.CreateDirectConversationRequest;

import java.util.List;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@RestController
@RequestMapping("/api/projects/{projectId}/chat")
public class ChatController {

    private final ChatService chatService;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatController(
            ChatService chatService,
            UserRepository userRepository,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.chatService = chatService;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @PostMapping("/conversations")
    public ResponseEntity<ChatConversationResponse> createConversation(
            @PathVariable Long projectId,
            @RequestParam String name,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        ChatConversation conversation =
                chatService.createProjectConversation(
                        projectId,
                        name,
                        currentUser
                );

        return ResponseEntity.ok(
                new ChatConversationResponse(conversation)
        );
    }
    @PostMapping("/direct")
    public ResponseEntity<ChatConversationResponse> createDirectConversation(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateDirectConversationRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        ChatConversation conversation =
                chatService.createDirectConversation(
                        projectId,
                        request.getTargetUserId(),
                        currentUser
                );

        return ResponseEntity.ok(
                new ChatConversationResponse(conversation)
        );
    }
    @GetMapping("/conversations")
    public ResponseEntity<List<ChatConversationResponse>> getConversations(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        List<ChatConversation> conversations =
                chatService.getProjectConversations(
                        projectId,
                        currentUser
                );

        return ResponseEntity.ok(
                conversations.stream()
                        .map(ChatConversationResponse::new)
                        .toList()
        );
    }

    private User getCurrentUser(
            Authentication authentication
    ) {
        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );
    }
    @GetMapping("/conversations/{conversationId}/participants")
    public ResponseEntity<List<ChatParticipantResponse>> getParticipants(
            @PathVariable Long projectId,
            @PathVariable Long conversationId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        List<ChatParticipant> participants =
                chatService.getConversationParticipants(
                        conversationId,
                        currentUser
                );

        return ResponseEntity.ok(
                participants.stream()
                        .map(ChatParticipantResponse::new)
                        .toList()
        );
    }
    @PostMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @PathVariable Long projectId,
            @PathVariable Long conversationId,
            @Valid @RequestBody SendChatMessageRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        ChatMessage message =
                chatService.sendMessage(
                        projectId,
                        conversationId,
                        request.getContent(),
                        currentUser
                );

        boolean read =
                chatService.isMessageReadByUser(
                        message,
                        currentUser
                );

        ChatMessageResponse response =
                new ChatMessageResponse(message, read);

        // Broadcast the saved message to conversation subscribers.
        messagingTemplate.convertAndSend(
                "/topic/chat/" + conversationId,
                new ChatMessageResponse(message, false)
        );

        return ResponseEntity.ok(response);
    }
    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<List<ChatMessageResponse>> getMessages(
            @PathVariable Long projectId,
            @PathVariable Long conversationId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        List<ChatMessage> messages =
                chatService.getConversationMessages(
                        projectId,
                        conversationId,
                        currentUser
                );

        return ResponseEntity.ok(
                messages.stream()
                        .map(message ->
                                new ChatMessageResponse(
                                        message,
                                        chatService.isMessageReadByUser(
                                                message,
                                                currentUser
                                        )
                                )
                        )
                        .toList()
        );
    }
    @PostMapping("/conversations/{conversationId}/messages/{messageId}/read")
    public ResponseEntity<String> markMessageAsRead(
            @PathVariable Long projectId,
            @PathVariable Long conversationId,
            @PathVariable Long messageId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        chatService.markMessageAsRead(
                projectId,
                conversationId,
                messageId,
                currentUser
        );

        return ResponseEntity.ok(
                "Message marked as read"
        );
    }
    @GetMapping("/conversations/{conversationId}/unread-count")
    public ResponseEntity<Long> getUnreadMessageCount(

            @PathVariable Long projectId,
            @PathVariable Long conversationId,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        long unreadCount =
                chatService.getUnreadMessageCount(
                        projectId,
                        conversationId,
                        currentUser
                );

        return ResponseEntity.ok(unreadCount);
    }
}