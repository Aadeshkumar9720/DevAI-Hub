package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubWebhookRetryPreviewResponse;
import com.devaihub.backend.entity.GitHubWebhookEvent;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.GitHubWebhookEventRepository;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GitHubWebhookRetryPreviewService {

    private static final int MAX_RETRY_ATTEMPTS = 5;

    private final GitHubWebhookEventRepository webhookEventRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;

    public GitHubWebhookRetryPreviewService(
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
    public GitHubWebhookRetryPreviewResponse getRetryPreview(
            Long projectId,
            Long eventId
    ) {

        if (projectId == null) {
            throw new IllegalArgumentException(
                    "Project ID is required"
            );
        }

        if (eventId == null) {
            throw new IllegalArgumentException(
                    "Webhook event ID is required"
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

        GitHubWebhookEvent event =
                webhookEventRepository
                        .findByIdAndProjectId(
                                eventId,
                                projectId
                        )
                        .orElseThrow(
                                () -> new IllegalArgumentException(
                                        "GitHub webhook event not found"
                                )
                        );

        Integer retryCount =
                event.getRetryCount();

        if (retryCount == null) {
            retryCount = 0;
        }

        int remainingRetries =
                Math.max(
                        0,
                        MAX_RETRY_ATTEMPTS - retryCount
                );

        boolean processed =
                Boolean.TRUE.equals(
                        event.getProcessed()
                );

        boolean payloadAvailable =
                event.getPayload() != null
                        && !event.getPayload().isBlank();

        /*
         * A webhook event that has already been
         * successfully processed must never be
         * considered eligible for retry.
         */
        boolean eligible =
                !processed
                        && retryCount < MAX_RETRY_ATTEMPTS
                        && payloadAvailable;

        return new GitHubWebhookRetryPreviewResponse(
                event.getId(),
                event.getEventType(),
                event.getAction(),
                event.getRepositoryFullName(),
                retryCount,
                MAX_RETRY_ATTEMPTS,
                remainingRetries,
                payloadAvailable,
                eligible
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
                userRepository
                        .findByEmail(
                                authentication.getName()
                        )
                        .orElseThrow(
                                () -> new AccessDeniedException(
                                        "Authenticated user not found"
                                )
                        );

        boolean isOwner =
                project.getOwner() != null
                        && project.getOwner()
                        .getId()
                        .equals(
                                currentUser.getId()
                        );

        boolean isMember =
                projectMemberRepository
                        .existsByProjectAndUser(
                                project,
                                currentUser
                        );

        if (!isOwner && !isMember) {

            throw new AccessDeniedException(
                    "You are not authorized to preview "
                            + "this project's GitHub webhook retry"
            );
        }
    }
}