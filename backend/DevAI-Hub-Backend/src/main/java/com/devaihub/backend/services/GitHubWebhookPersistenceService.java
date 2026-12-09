package com.devaihub.backend.services;

import com.devaihub.backend.entity.GitHubWebhookEvent;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.repository.GitHubWebhookEventRepository;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class GitHubWebhookPersistenceService {

    private final GitHubWebhookEventRepository webhookEventRepository;
    private final ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository;
    private final ObjectMapper objectMapper;
    private final GitHubWebhookActivityService
            githubWebhookActivityService;

    public GitHubWebhookPersistenceService(
            GitHubWebhookEventRepository webhookEventRepository,
            ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository,
            ObjectMapper objectMapper,
            GitHubWebhookActivityService githubWebhookActivityService
    ) {
        this.webhookEventRepository =
                webhookEventRepository;

        this.projectGitHubRepositoryRepository =
                projectGitHubRepositoryRepository;

        this.objectMapper =
                objectMapper;

        this.githubWebhookActivityService =
                githubWebhookActivityService;
    }

    @Transactional
    public GitHubWebhookEvent persistIncomingEvent(
            String deliveryId,
            String eventType,
            byte[] payload
    ) {

        if (deliveryId == null
                || deliveryId.isBlank()) {

            throw new IllegalArgumentException(
                    "GitHub delivery ID is required"
            );
        }

        if (eventType == null
                || eventType.isBlank()) {

            throw new IllegalArgumentException(
                    "GitHub event type is required"
            );
        }

        if (payload == null
                || payload.length == 0) {

            throw new IllegalArgumentException(
                    "GitHub webhook payload is empty"
            );
        }

        Optional<GitHubWebhookEvent> existing =
                webhookEventRepository
                        .findByDeliveryId(deliveryId);

        if (existing.isPresent()) {

            return existing.get();
        }

        try {

            JsonNode root =
                    objectMapper.readTree(payload);

            JsonNode repository =
                    root.path("repository");

            String repositoryFullName =
                    repository
                            .path("full_name")
                            .asText(null);

            if (repositoryFullName == null
                    || repositoryFullName.isBlank()) {

                return null;
            }

            Optional<ProjectGitHubRepository>
                    projectRepository =
                    projectGitHubRepositoryRepository
                            .findByGithubFullName(
                                    repositoryFullName
                            );

            if (projectRepository.isEmpty()) {

                return null;
            }

            String action =
                    root.has("action")
                            ? root.path("action")
                            .asText(null)
                            : null;

            GitHubWebhookEvent webhookEvent =
                    new GitHubWebhookEvent();

            webhookEvent.setProject(
                    projectRepository
                            .get()
                            .getProject()
            );

            webhookEvent.setDeliveryId(
                    deliveryId
            );

            webhookEvent.setEventType(
                    eventType
            );

            webhookEvent.setAction(
                    action
            );

            webhookEvent.setRepositoryFullName(repositoryFullName);

            webhookEvent.setPayload(
                    new String(
                            payload,
                            java.nio.charset.StandardCharsets.UTF_8
                    )
            );

            webhookEvent.setProcessed(false);

            webhookEvent.setProcessingMessage(
                    "Webhook event received"
            );

            return webhookEventRepository.save(
                    webhookEvent
            );

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Failed to persist GitHub webhook event",
                    exception
            );
        }
    }

    @Transactional
    public GitHubWebhookEvent markProcessed(
            Long eventId,
            String processingMessage
    ) {

        GitHubWebhookEvent event =
                webhookEventRepository
                        .findById(eventId)
                        .orElseThrow(
                                () -> new RuntimeException(
                                        "GitHub webhook event not found"
                                )
                        );

        event.setProcessed(true);

        event.setProcessedAt(
                LocalDateTime.now()
        );

        event.setProcessingMessage(
                processingMessage
        );

        return webhookEventRepository.save(event);
    }
    @Transactional
    public void createActivityForWebhook(
            GitHubWebhookEvent webhookEvent,
            String githubLogin,
            String action,
            String description
    ) {

        githubWebhookActivityService.createActivityLog(
                webhookEvent,
                githubLogin,
                action,
                description
        );
    }
}