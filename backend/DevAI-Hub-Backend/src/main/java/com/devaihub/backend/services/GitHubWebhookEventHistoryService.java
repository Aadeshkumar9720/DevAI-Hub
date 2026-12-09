package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubWebhookEventResponse;
import com.devaihub.backend.entity.GitHubWebhookEvent;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.GitHubWebhookEventRepository;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GitHubWebhookEventHistoryService {

    private final GitHubWebhookEventRepository
            webhookEventRepository;

    private final ProjectRepository projectRepository;

    private final ProjectMemberRepository
            projectMemberRepository;

    private final UserRepository userRepository;

    public GitHubWebhookEventHistoryService(
            GitHubWebhookEventRepository webhookEventRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository
    ) {
        this.webhookEventRepository =
                webhookEventRepository;

        this.projectRepository =
                projectRepository;

        this.projectMemberRepository =
                projectMemberRepository;

        this.userRepository =
                userRepository;
    }

    @Transactional(readOnly = true)
    public Page<GitHubWebhookEventResponse>
    getProjectWebhookEvents(
            Long projectId,
            String eventType,
            Boolean processed,
            Pageable pageable
    ) {

        if (projectId == null) {
            throw new IllegalArgumentException(
                    "Project ID is required"
            );
        }

        Project project =
                projectRepository.findById(projectId)
                        .orElseThrow(
                                () -> new IllegalArgumentException(
                                        "Project not found"
                                )
                        );

        validateProjectAccess(project);

        String normalizedEventType = null;

        if (eventType != null
                && !eventType.isBlank()) {

            normalizedEventType =
                    eventType.trim().toLowerCase();
        }

        Page<GitHubWebhookEvent> events;

        if (normalizedEventType != null
                && processed != null) {

            events =
                    webhookEventRepository
                            .findByProjectIdAndEventTypeAndProcessedOrderByReceivedAtDesc(
                                    projectId,
                                    normalizedEventType,
                                    processed,
                                    pageable
                            );

        } else if (normalizedEventType != null) {

            events =
                    webhookEventRepository
                            .findByProjectIdAndEventTypeOrderByReceivedAtDesc(
                                    projectId,
                                    normalizedEventType,
                                    pageable
                            );

        } else if (processed != null) {

            events =
                    webhookEventRepository
                            .findByProjectIdAndProcessedOrderByReceivedAtDesc(
                                    projectId,
                                    processed,
                                    pageable
                            );

        } else {

            events =
                    webhookEventRepository
                            .findByProjectIdOrderByReceivedAtDesc(
                                    projectId,
                                    pageable
                            );
        }

        return events.map(
                this::toResponse
        );
    }

    private void validateProjectAccess(
            Project project
    ) {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw new AccessDeniedException(
                    "Authentication is required"
            );
        }

        User currentUser =
                userRepository.findByEmail(
                        authentication.getName()
                ).orElseThrow(
                        () -> new AccessDeniedException(
                                "Authenticated user not found"
                        )
                );

        boolean isOwner =
                project.getOwner() != null
                        && project.getOwner()
                        .getId()
                        .equals(currentUser.getId());

        boolean isMember =
                projectMemberRepository
                        .existsByProjectAndUser(
                                project,
                                currentUser
                        );

        if (!isOwner && !isMember) {
            throw new AccessDeniedException(
                    "You are not authorized to view "
                            + "this project's GitHub webhook events"
            );
        }
    }

    private GitHubWebhookEventResponse toResponse(
            GitHubWebhookEvent event
    ) {

        return new GitHubWebhookEventResponse(
                event.getId(),
                event.getDeliveryId(),
                event.getEventType(),
                event.getAction(),
                event.getRepositoryFullName(),
                event.getReceivedAt(),
                event.getProcessedAt(),
                event.getProcessed(),
                event.getProcessingMessage(),
                event.getRetryCount(),
                event.getLastRetryAt()
        );
    }
}