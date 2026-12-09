package com.devaihub.backend.services;

import com.devaihub.backend.entity.ActivityLog;
import com.devaihub.backend.entity.GitHubConnection;
import com.devaihub.backend.entity.GitHubWebhookEvent;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ActivityLogRepository;
import com.devaihub.backend.repository.GitHubConnectionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class GitHubWebhookActivityService {

    private final ActivityLogRepository activityLogRepository;
    private final GitHubConnectionRepository githubConnectionRepository;

    public GitHubWebhookActivityService(
            ActivityLogRepository activityLogRepository,
            GitHubConnectionRepository githubConnectionRepository
    ) {
        this.activityLogRepository = activityLogRepository;
        this.githubConnectionRepository = githubConnectionRepository;
    }

    @Transactional
    public Optional<ActivityLog> createActivityLog(
            GitHubWebhookEvent webhookEvent,
            String githubLogin,
            String action,
            String description
    ) {
        if (webhookEvent == null) {
            return Optional.empty();
        }

        if (webhookEvent.getProject() == null) {
            return Optional.empty();
        }

        if (githubLogin == null || githubLogin.isBlank()) {
            return Optional.empty();
        }

        Optional<GitHubConnection> connection =
                githubConnectionRepository.findByGithubLogin(githubLogin);

        if (connection.isEmpty() || connection.get().getUser() == null) {
            return Optional.empty();
        }

        User user = connection.get().getUser();

        ActivityLog activityLog = new ActivityLog();

        activityLog.setProject(webhookEvent.getProject());
        activityLog.setUser(user);
        activityLog.setAction(
                action == null || action.isBlank()
                        ? "GITHUB_WEBHOOK"
                        : action
        );
        activityLog.setEntityType("GITHUB");
        activityLog.setEntityId(webhookEvent.getId());
        activityLog.setDescription(
                description == null || description.isBlank()
                        ? "GitHub webhook event received"
                        : description
        );
        activityLog.setSuccessful(true);

        return Optional.of(
                activityLogRepository.save(activityLog)
        );
    }

    @Transactional
    public Optional<ActivityLog> createRetryActivityLog(
            GitHubWebhookEvent webhookEvent,
            String githubLogin,
            String description,
            boolean successful
    ) {
        if (webhookEvent == null) {
            return Optional.empty();
        }

        if (webhookEvent.getProject() == null) {
            return Optional.empty();
        }

        if (githubLogin == null || githubLogin.isBlank()) {
            return Optional.empty();
        }

        Optional<GitHubConnection> connection =
                githubConnectionRepository.findByGithubLogin(githubLogin);

        if (connection.isEmpty() || connection.get().getUser() == null) {
            return Optional.empty();
        }

        User user = connection.get().getUser();

        return saveRetryActivityLog(
                webhookEvent,
                user,
                description,
                successful
        );
    }

    /**
     * Creates a retry audit entry using the authenticated
     * DevAI Hub user who initiated the retry.
     *
     * This is important for manual retry operations because
     * the stored GitHub payload may be invalid or may not
     * contain a sender.login.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<ActivityLog> createRetryActivityLog(
            GitHubWebhookEvent webhookEvent,
            User retryingUser,
            String description,
            boolean successful
    ) {
        if (webhookEvent == null) {
            return Optional.empty();
        }

        if (webhookEvent.getProject() == null) {
            return Optional.empty();
        }

        if (retryingUser == null) {
            return Optional.empty();
        }

        return saveRetryActivityLog(
                webhookEvent,
                retryingUser,
                description,
                successful
        );
    }

    private Optional<ActivityLog> saveRetryActivityLog(
            GitHubWebhookEvent webhookEvent,
            User user,
            String description,
            boolean successful
    ) {
        ActivityLog activityLog = new ActivityLog();

        activityLog.setProject(webhookEvent.getProject());
        activityLog.setUser(user);
        activityLog.setAction("GITHUB_WEBHOOK_RETRY");
        activityLog.setEntityType("GITHUB");
        activityLog.setEntityId(webhookEvent.getId());
        activityLog.setDescription(
                description == null || description.isBlank()
                        ? "GitHub webhook event retry attempted"
                        : description
        );
        activityLog.setSuccessful(successful);

        return Optional.of(
                activityLogRepository.save(activityLog)
        );
    }
}