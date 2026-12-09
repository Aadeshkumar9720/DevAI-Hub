package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubWebhookRetrySummaryResponse;
import com.devaihub.backend.entity.ActivityLog;
import com.devaihub.backend.entity.GitHubWebhookEvent;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ActivityLogRepository;
import com.devaihub.backend.repository.GitHubWebhookEventRepository;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class GitHubWebhookRetrySummaryService {

    private final ActivityLogRepository activityLogRepository;
    private final GitHubWebhookEventRepository webhookEventRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;

    public GitHubWebhookRetrySummaryService(
            ActivityLogRepository activityLogRepository,
            GitHubWebhookEventRepository webhookEventRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository
    ) {
        this.activityLogRepository =
                activityLogRepository;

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
    public GitHubWebhookRetrySummaryResponse getRetrySummary(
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

        List<ActivityLog> retryLogs =
                activityLogRepository
                        .findByProjectIdAndEntityTypeAndEntityIdAndActionOrderByCreatedAtDesc(
                                projectId,
                                "GITHUB",
                                event.getId(),
                                "GITHUB_WEBHOOK_RETRY"
                        );

        int totalAttempts =
                retryLogs.size();

        int successfulAttempts = 0;

        int failedAttempts = 0;

        LocalDateTime lastAttemptAt = null;

        for (ActivityLog retryLog : retryLogs) {

            if (Boolean.TRUE.equals(
                    retryLog.isSuccessful()
            )) {
                successfulAttempts++;
            } else {
                failedAttempts++;
            }

            if (lastAttemptAt == null
                    && retryLog.getCreatedAt() != null) {

                lastAttemptAt =
                        retryLog.getCreatedAt();
            }
        }

        return new GitHubWebhookRetrySummaryResponse(
                event.getId(),
                totalAttempts,
                successfulAttempts,
                failedAttempts,
                lastAttemptAt,
                failedAttempts > 0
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
                    "You are not authorized to view "
                            + "this project's GitHub webhook retry summary"
            );
        }
    }
}