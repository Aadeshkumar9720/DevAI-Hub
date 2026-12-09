package com.devaihub.backend.services;

import com.devaihub.backend.entity.*;
import com.devaihub.backend.repository.ChatConversationRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.devaihub.backend.repository.ChatParticipantRepository;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ChatMessageRepository;
import com.devaihub.backend.entity.ChatMessage;
import com.devaihub.backend.repository.ChatMessageReadRepository;
import com.devaihub.backend.repository.UserRepository;

import java.util.List;

@Service
public class ChatService {

    private final ChatConversationRepository chatConversationRepository;
    private final ProjectRepository projectRepository;
    private final ProjectAuthorizationService authorizationService;
    private final ChatParticipantRepository chatParticipantRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatMessageReadRepository chatMessageReadRepository;
    private final UserRepository userRepository;

    public ChatService(
            ChatConversationRepository chatConversationRepository,
            ProjectRepository projectRepository,
            ProjectAuthorizationService authorizationService,
            ChatParticipantRepository chatParticipantRepository,
            ProjectMemberRepository projectMemberRepository,
            ChatMessageRepository chatMessageRepository,
            ChatMessageReadRepository chatMessageReadRepository,
            UserRepository userRepository
    ) {
        this.chatConversationRepository = chatConversationRepository;
        this.projectRepository = projectRepository;
        this.authorizationService = authorizationService;
        this.chatParticipantRepository = chatParticipantRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.chatMessageReadRepository = chatMessageReadRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ChatConversation createProjectConversation(
            Long projectId,
            String name,
            User currentUser
    ) {
        Project project = getAuthorizedProject(
                projectId,
                currentUser
        );
        if (chatConversationRepository.existsByProjectAndName(
                project,
                name
        )) {
            throw new RuntimeException(
                    "A chat conversation with this name already exists"
            );
        }
        ChatConversation conversation = new ChatConversation();

        conversation.setProject(project);
        conversation.setName(name);
        conversation.setType(
                ChatConversation.ConversationType.PROJECT
        );

        ChatConversation savedConversation =
                chatConversationRepository.save(conversation);

        addProjectParticipants(
                savedConversation,
                project
        );

        return savedConversation;
    }
    private void addProjectParticipants(
            ChatConversation conversation,
            Project project
    ) {
        User owner = project.getOwner();

        if (!chatParticipantRepository.existsByConversationAndUser(
                conversation,
                owner
        )) {
            chatParticipantRepository.save(
                    new ChatParticipant(
                            conversation,
                            owner
                    )
            );
        }

        List<ProjectMember> members =
                projectMemberRepository.findByProject(project);

        for (com.devaihub.backend.entity.ProjectMember member : members) {

            if (!member.isActive()) {
                continue;
            }

            User user = member.getUser();

            if (chatParticipantRepository.existsByConversationAndUser(
                    conversation,
                    user
            )) {
                continue;
            }

            chatParticipantRepository.save(
                    new com.devaihub.backend.entity.ChatParticipant(
                            conversation,
                            user
                    )
            );
        }
    }
    @Transactional(readOnly = true)
    public List<ChatConversation> getProjectConversations(
            Long projectId,
            User currentUser
    ) {
        Project project = getAuthorizedProject(
                projectId,
                currentUser
        );

        return chatParticipantRepository
                .findConversationsByProjectAndUser(
                        project,
                        currentUser
                );
    }

    private Project getAuthorizedProject(
            Long projectId,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        if (!authorizationService.isOwner(
                project,
                currentUser
        )) {
            authorizationService.getMembership(
                    project,
                    currentUser
            );
        }

        return project;
    }
    @Transactional(readOnly = true)
    public List<ChatParticipant> getConversationParticipants(
            Long conversationId,
            User currentUser
    ) {
        ChatConversation conversation =
                chatConversationRepository.findById(conversationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Chat conversation not found"
                                )
                        );

        Project project = conversation.getProject();

        if (project == null) {
            throw new RuntimeException(
                    "This conversation is not a project conversation"
            );
        }

        getAuthorizedProject(
                project.getId(),
                currentUser
        );

        return chatParticipantRepository.findByConversation(
                conversation
        );
    }
    @Transactional
    public ChatMessage sendMessage(
            Long projectId,
            Long conversationId,
            String content,
            User currentUser
    ) {
        ChatConversation conversation =
                chatConversationRepository.findById(conversationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Chat conversation not found"
                                )
                        );

        Project project = conversation.getProject();

        if (project == null) {
            throw new RuntimeException(
                    "This conversation is not a project conversation"
            );
        }

        if (!project.getId().equals(projectId)) {
            throw new RuntimeException(
                    "Conversation does not belong to this project"
            );
        }

        getAuthorizedProject(
                projectId,
                currentUser
        );

        boolean isParticipant =
                chatParticipantRepository
                        .existsByConversationAndUser(
                                conversation,
                                currentUser
                        );

        if (!isParticipant) {
            throw new RuntimeException(
                    "User is not a participant in this conversation"
            );
        }

        ChatMessage message = new ChatMessage(
                conversation,
                currentUser,
                content
        );

        return chatMessageRepository.save(message);
    }
    @Transactional
    public ChatMessage sendMessage(
            Long conversationId,
            String content,
            User currentUser
    ) {
        ChatConversation conversation =
                chatConversationRepository.findById(conversationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Chat conversation not found"
                                )
                        );

        Project project = conversation.getProject();

        if (project == null) {
            throw new RuntimeException(
                    "This conversation is not a project conversation"
            );
        }

        return sendMessage(
                project.getId(),
                conversationId,
                content,
                currentUser
        );
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> getConversationMessages(
            Long projectId,
            Long conversationId,
            User currentUser
    ) {
        ChatConversation conversation =
                chatConversationRepository.findById(conversationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Chat conversation not found"
                                )
                        );

        Project project = conversation.getProject();

        if (project == null) {
            throw new RuntimeException(
                    "This conversation is not a project conversation"
            );
        }

        if (!project.getId().equals(projectId)) {
            throw new RuntimeException(
                    "Conversation does not belong to this project"
            );
        }

        getAuthorizedProject(
                projectId,
                currentUser
        );

        boolean isParticipant =
                chatParticipantRepository
                        .existsByConversationAndUser(
                                conversation,
                                currentUser
                        );

        if (!isParticipant) {
            throw new RuntimeException(
                    "User is not a participant in this conversation"
            );
        }

        return chatMessageRepository
                .findByConversationOrderBySentAtAsc(
                        conversation
                );
    }
    @Transactional
    public void markMessageAsRead(
            Long projectId,
            Long conversationId,
            Long messageId,
            User currentUser
    ) {
        ChatConversation conversation =
                chatConversationRepository.findById(conversationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Chat conversation not found"
                                )
                        );

        Project project = conversation.getProject();

        if (project == null) {
            throw new RuntimeException(
                    "This conversation is not a project conversation"
            );
        }

        if (!project.getId().equals(projectId)) {
            throw new RuntimeException(
                    "Conversation does not belong to this project"
            );
        }

        getAuthorizedProject(
                projectId,
                currentUser
        );

        boolean isParticipant =
                chatParticipantRepository
                        .existsByConversationAndUser(
                                conversation,
                                currentUser
                        );

        if (!isParticipant) {
            throw new RuntimeException(
                    "User is not a participant in this conversation"
            );
        }

        ChatMessage message =
                chatMessageRepository.findById(messageId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Chat message not found"
                                )
                        );

        if (!message.getConversation()
                .getId()
                .equals(conversationId)) {

            throw new RuntimeException(
                    "Message does not belong to this conversation"
            );
        }

        if (chatMessageReadRepository
                .existsByMessageAndUser(
                        message,
                        currentUser
                )) {
            return;
        }

        ChatMessageRead messageRead =
                new ChatMessageRead(
                        message,
                        currentUser
                );

        chatMessageReadRepository.save(messageRead);
    }
    @Transactional(readOnly = true)
    public long getUnreadMessageCount(
            Long projectId,
            Long conversationId,
            User currentUser
    ) {
        ChatConversation conversation =
                chatConversationRepository.findById(conversationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Chat conversation not found"
                                )
                        );

        Project project = conversation.getProject();

        if (project == null) {
            throw new RuntimeException(
                    "This conversation is not a project conversation"
            );
        }

        if (!project.getId().equals(projectId)) {
            throw new RuntimeException(
                    "Conversation does not belong to this project"
            );
        }

        getAuthorizedProject(
                projectId,
                currentUser
        );

        boolean isParticipant =
                chatParticipantRepository
                        .existsByConversationAndUser(
                                conversation,
                                currentUser
                        );

        if (!isParticipant) {
            throw new RuntimeException(
                    "User is not a participant in this conversation"
            );
        }

        return chatMessageReadRepository.countUnreadMessages(
                conversation,
                currentUser
        );
    }

    public boolean isMessageReadByUser(
            ChatMessage message,
            User user
    ) {
        return chatMessageReadRepository
                .existsByMessageAndUser(
                        message,
                        user
                );
    }
    @Transactional
    public ChatConversation createDirectConversation(
            Long projectId,
            Long targetUserId,
            User currentUser
    ) {

        Project project = getAuthorizedProject(
                projectId,
                currentUser
        );

        User targetUser =
                userRepository.findById(targetUserId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Target user not found"
                                )
                        );
        List<ChatConversation> existingConversations =
                chatParticipantRepository
                        .findDirectConversationsBetweenUsers(
                                currentUser.getId(),
                                targetUser.getId()
                        );

        for (ChatConversation existingConversation : existingConversations) {

            if (existingConversation.getProject() != null
                    && existingConversation.getProject().getId()
                    .equals(project.getId())) {

                return existingConversation;
            }
        }

        // Both users must be active project members
        boolean currentUserIsMember =
                project.getOwner().getId().equals(currentUser.getId())
                        || projectMemberRepository
                        .findByProjectAndUserAndActiveTrue(
                                project,
                                currentUser
                        )
                        .isPresent();

        if (!currentUserIsMember) {
            throw new RuntimeException(
                    "Current user is not an active project member"
            );
        }

        boolean targetUserIsMember =
                project.getOwner().getId().equals(targetUser.getId())
                        || projectMemberRepository
                        .findByProjectAndUserAndActiveTrue(
                                project,
                                targetUser
                        )
                        .isPresent();

        if (!targetUserIsMember) {
            throw new RuntimeException(
                    "Target user is not an active member of this project"
            );
        }

        String conversationName =
                currentUser.getId() < targetUser.getId()
                        ? "DM-" + currentUser.getId()
                        + "-" + targetUser.getId()
                        : "DM-" + targetUser.getId()
                        + "-" + currentUser.getId();

        ChatConversation conversation =
                new ChatConversation();

        conversation.setProject(project);
        conversation.setName(conversationName);
        conversation.setType(
                ChatConversation.ConversationType.DIRECT
        );

        ChatConversation savedConversation =
                chatConversationRepository.save(conversation);

        chatParticipantRepository.save(
                new ChatParticipant(
                        savedConversation,
                        currentUser
                )
        );

        chatParticipantRepository.save(
                new ChatParticipant(
                        savedConversation,
                        targetUser
                )
        );

        return savedConversation;
    }
}