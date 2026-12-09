package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubWebhookEventResponse;
import com.devaihub.backend.entity.GitHubWebhookEvent;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.exception.GitHubWebhookRetryException;
import com.devaihub.backend.repository.GitHubWebhookEventRepository;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

@Service
public class GitHubWebhookEventRetryService {

    private static final Logger logger =
            LoggerFactory.getLogger(GitHubWebhookEventRetryService.class);

    private static final int MAX_RETRY_ATTEMPTS = 5;

    private final GitHubWebhookEventRepository webhookEventRepository;

    private final ProjectRepository projectRepository;

    private final ProjectMemberRepository projectMemberRepository;

    private final UserRepository userRepository;

    private final GitHubWebhookEventProcessorService eventProcessorService;

    private final GitHubWebhookActivityService webhookActivityService;

    private final ObjectMapper objectMapper;

    public GitHubWebhookEventRetryService(
            GitHubWebhookEventRepository webhookEventRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            GitHubWebhookEventProcessorService eventProcessorService,
            GitHubWebhookActivityService webhookActivityService,
            ObjectMapper objectMapper
    ) {
        this.webhookEventRepository =
                webhookEventRepository;

        this.projectRepository =
                projectRepository;

        this.projectMemberRepository =
                projectMemberRepository;

        this.userRepository =
                userRepository;

        this.eventProcessorService =
                eventProcessorService;

        this.webhookActivityService =
                webhookActivityService;

        this.objectMapper =
                objectMapper;
    }

    @Transactional(noRollbackFor = RuntimeException.class)
    public GitHubWebhookEventResponse retryWebhookEvent(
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

        /*
         * Validate authorization and capture the authenticated
         * DevAI Hub user who initiated this retry.
         */
        User retryingUser =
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

        if (Boolean.TRUE.equals(event.getProcessed())) {
            throw new GitHubWebhookRetryException(
                    "This webhook event has already been successfully processed and does not require a retry"
            );
        }

        Integer currentRetryCount =
                event.getRetryCount();

        if (currentRetryCount == null) {
            currentRetryCount = 0;
        }

        if (currentRetryCount >= MAX_RETRY_ATTEMPTS) {
            throw new GitHubWebhookRetryException(
                    "Maximum webhook retry limit of "
                            + MAX_RETRY_ATTEMPTS
                            + " attempts has been reached"
            );
        }

        java.time.LocalDateTime retryTime =
                java.time.LocalDateTime.now();

        /*
         * Count this retry attempt immediately.
         */
        event.setRetryCount(
                currentRetryCount + 1
        );

        event.setLastRetryAt(
                retryTime
        );

        /*
         * Persist retry attempt state before processing.
         */
        webhookEventRepository.save(event);

        String storedPayload =
                event.getPayload();

        try {

            if (storedPayload == null
                    || storedPayload.isBlank()) {

                throw new GitHubWebhookRetryException(
                        "This webhook event cannot be retried because "
                                + "its original payload was not stored"
                );
            }

            byte[] payload =
                    storedPayload.getBytes(
                            java.nio.charset.StandardCharsets.UTF_8
                    );

            String processingMessage =
                    eventProcessorService.processEvent(
                            event.getEventType(),
                            payload
                    );

            /*
             * Retry succeeded.
             */
            event.setProcessed(true);

            event.setProcessedAt(
                    retryTime
            );

            event.setProcessingMessage(
                    "Webhook event successfully retried: "
                            + processingMessage
            );

            GitHubWebhookEvent savedEvent =
                    webhookEventRepository.save(event);

            /*
             * Audit is isolated from the core retry result.
             *
             * If audit creation fails, the webhook retry must
             * still remain successful.
             */
            try {

                webhookActivityService.createRetryActivityLog(
                        savedEvent,
                        retryingUser,
                        "GitHub webhook event "
                                + savedEvent.getId()
                                + " successfully retried",
                        true
                );

            } catch (Exception auditException) {

                logger.error(
                        "Failed to create successful retry audit for webhook event {}. "
                                + "The webhook retry itself remains successful.",
                        savedEvent.getId(),
                        auditException
                );
            }

            return new GitHubWebhookEventResponse(
                    savedEvent.getId(),
                    savedEvent.getDeliveryId(),
                    savedEvent.getEventType(),
                    savedEvent.getAction(),
                    savedEvent.getRepositoryFullName(),
                    savedEvent.getReceivedAt(),
                    savedEvent.getProcessedAt(),
                    savedEvent.getProcessed(),
                    savedEvent.getProcessingMessage(),
                    savedEvent.getRetryCount(),
                    savedEvent.getLastRetryAt()
            );

        } catch (Exception exception) {

            /*
             * Retry processing failed.
             */
            event.setProcessed(false);

            event.setProcessedAt(null);

            String failureMessage =
                    exception.getMessage();

            if (failureMessage == null
                    || failureMessage.isBlank()) {

                failureMessage =
                        exception.getClass()
                                .getSimpleName();
            }

            event.setProcessingMessage(
                    "Webhook retry failed: "
                            + failureMessage
            );

            GitHubWebhookEvent savedEvent =
                    webhookEventRepository.save(event);

            /*
             * Audit failure must never replace or hide the
             * original webhook processing failure.
             */
            try {

                webhookActivityService.createRetryActivityLog(
                        savedEvent,
                        retryingUser,
                        "GitHub webhook event "
                                + savedEvent.getId()
                                + " retry failed: "
                                + failureMessage,
                        false
                );

            } catch (Exception auditException) {

                logger.error(
                        "Failed to create failed-retry audit for webhook event {}. "
                                + "The original webhook retry failure remains unchanged.",
                        savedEvent.getId(),
                        auditException
                );
            }

            if (exception instanceof GitHubWebhookRetryException) {
                throw (GitHubWebhookRetryException) exception;
            }

            throw new GitHubWebhookRetryException(
                    "Failed to retry GitHub webhook event: "
                            + savedEvent.getProcessingMessage(),
                    exception
            );
        }
    }

    private User validateProjectAccess(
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
                    "You are not authorized to retry "
                            + "this project's GitHub webhook event"
            );
        }

        return currentUser;
    }
}