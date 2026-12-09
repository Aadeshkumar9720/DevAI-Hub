package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubWebhookSummaryResponse;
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
public class GitHubWebhookSummaryService {

    private final GitHubWebhookEventRepository
            webhookEventRepository;

    private final ProjectRepository projectRepository;

    private final ProjectMemberRepository
            projectMemberRepository;

    private final UserRepository userRepository;

    public GitHubWebhookSummaryService(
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
    public GitHubWebhookSummaryResponse
    getProjectWebhookSummary(
            Long projectId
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

        long totalEvents =
                webhookEventRepository
                        .countByProjectId(projectId);

        long processedEvents =
                webhookEventRepository
                        .countByProjectIdAndProcessed(
                                projectId,
                                true
                        );

        long unprocessedEvents =
                webhookEventRepository
                        .countByProjectIdAndProcessed(
                                projectId,
                                false
                        );

        long pushEvents =
                webhookEventRepository
                        .countByProjectIdAndEventType(
                                projectId,
                                "push"
                        );

        long pullRequestEvents =
                webhookEventRepository
                        .countByProjectIdAndEventType(
                                projectId,
                                "pull_request"
                        );

        long pullRequestReviewEvents =
                webhookEventRepository
                        .countByProjectIdAndEventType(
                                projectId,
                                "pull_request_review"
                        );

        long issueEvents =
                webhookEventRepository
                        .countByProjectIdAndEventType(
                                projectId,
                                "issues"
                        );

        long issueCommentEvents =
                webhookEventRepository
                        .countByProjectIdAndEventType(
                                projectId,
                                "issue_comment"
                        );

        return new GitHubWebhookSummaryResponse(
                projectId,
                totalEvents,
                processedEvents,
                unprocessedEvents,
                pushEvents,
                pullRequestEvents,
                pullRequestReviewEvents,
                issueEvents,
                issueCommentEvents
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
                            + "this project's GitHub webhook summary"
            );
        }
    }
}