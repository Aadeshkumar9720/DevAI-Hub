package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubWebhookResponse;
import com.devaihub.backend.entity.GitHubWebhookEvent;
import com.devaihub.backend.services.GitHubWebhookActivityService;
import com.devaihub.backend.services.GitHubWebhookEventProcessorService;
import com.devaihub.backend.services.GitHubWebhookPersistenceService;
import com.devaihub.backend.services.GitHubWebhookService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/github")
public class GitHubWebhookController {

    private final GitHubWebhookService webhookService;

    private final GitHubWebhookEventProcessorService
            eventProcessorService;

    private final GitHubWebhookPersistenceService
            webhookPersistenceService;

    private final GitHubWebhookActivityService
            webhookActivityService;

    private final ObjectMapper objectMapper;

    public GitHubWebhookController(
            GitHubWebhookService webhookService,
            GitHubWebhookEventProcessorService eventProcessorService,
            GitHubWebhookPersistenceService webhookPersistenceService,
            GitHubWebhookActivityService webhookActivityService,
            ObjectMapper objectMapper
    ) {
        this.webhookService =
                webhookService;

        this.eventProcessorService =
                eventProcessorService;

        this.webhookPersistenceService =
                webhookPersistenceService;

        this.webhookActivityService =
                webhookActivityService;

        this.objectMapper =
                objectMapper;
    }

    @PostMapping("/webhook")
    public ResponseEntity<GitHubWebhookResponse> receiveWebhook(
            @RequestHeader(value = "X-GitHub-Event", required = false)
            String event,

            @RequestHeader(value = "X-GitHub-Delivery", required = false)
            String deliveryId,

            @RequestHeader(value = "X-Hub-Signature-256", required = false)
            String signature,

            @RequestBody(required = false)
            byte[] payload
    ) {

        if (!webhookService.verifySignature(
                signature,
                payload
        )) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(
                            new GitHubWebhookResponse(
                                    false,
                                    event,
                                    deliveryId,
                                    "Invalid webhook signature"
                            )
                    );
        }

        if (event == null
                || event.isBlank()) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            new GitHubWebhookResponse(
                                    false,
                                    null,
                                    deliveryId,
                                    "Missing GitHub event header"
                            )
                    );
        }

        if (deliveryId == null
                || deliveryId.isBlank()) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            new GitHubWebhookResponse(
                                    false,
                                    event,
                                    null,
                                    "Missing GitHub delivery ID"
                            )
                    );
        }

        GitHubWebhookEvent webhookEvent = null;

        try {

            /*
             * Step 1:
             * Persist incoming webhook if repository
             * is mapped to a DevAI Hub project.
             */
            webhookEvent =
                    webhookPersistenceService
                            .persistIncomingEvent(
                                    deliveryId,
                                    event,
                                    payload
                            );

            /*
             * Duplicate delivery protection.
             */
            if (webhookEvent != null
                    && Boolean.TRUE.equals(
                    webhookEvent.getProcessed()
            )) {

                return ResponseEntity.ok(
                        new GitHubWebhookResponse(
                                true,
                                event,
                                deliveryId,
                                "GitHub webhook delivery already processed"
                        )
                );
            }

            /*
             * Step 2:
             * Process the GitHub event.
             */
            String processingMessage =
                    eventProcessorService.processEvent(
                            event,
                            payload
                    );

            /*
             * Step 3:
             * Create DevAI Hub Activity Log.
             *
             * Only mapped repositories have a
             * GitHubWebhookEvent, so unmapped repositories
             * will not create project activity.
             */
            if (webhookEvent != null) {

                String githubLogin =
                        extractGithubLogin(payload);

                String action =
                        extractAction(payload);

                webhookActivityService.createActivityLog(
                        webhookEvent,
                        githubLogin,
                        action,
                        processingMessage
                );

                /*
                 * Step 4:
                 * Mark webhook as processed.
                 */
                webhookPersistenceService.markProcessed(
                        webhookEvent.getId(),
                        processingMessage
                );
            }

            return ResponseEntity.ok(
                    new GitHubWebhookResponse(
                            true,
                            event,
                            deliveryId,
                            processingMessage
                    )
            );

        } catch (Exception exception) {

            // Keep the webhook event unprocessed so it remains eligible for retry.

            return ResponseEntity
                    .status(
                            HttpStatus.INTERNAL_SERVER_ERROR
                    )
                    .body(
                            new GitHubWebhookResponse(
                                    false,
                                    event,
                                    deliveryId,
                                    "Webhook event processing failed"
                            )
                    );
        }
    }

    private String extractGithubLogin(
            byte[] payload
    ) {

        try {

            JsonNode root =
                    objectMapper.readTree(payload);

            JsonNode sender =
                    root.path("sender");

            String login =
                    sender.path("login")
                            .asText(null);

            if (login == null
                    || login.isBlank()) {

                return null;
            }

            return login;

        } catch (Exception exception) {

            return null;
        }
    }

    private String extractAction(
            byte[] payload
    ) {

        try {

            JsonNode root =
                    objectMapper.readTree(payload);

            String action =
                    root.path("action")
                            .asText(null);

            if (action == null
                    || action.isBlank()) {

                return "push";
            }

            return action;

        } catch (Exception exception) {

            return "GITHUB_WEBHOOK";
        }
    }
}