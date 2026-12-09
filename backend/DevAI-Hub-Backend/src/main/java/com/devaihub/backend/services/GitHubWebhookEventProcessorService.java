package com.devaihub.backend.services;

import com.devaihub.backend.entity.ProjectGitHubRepository;

import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

@Service
public class GitHubWebhookEventProcessorService {

    private final ObjectMapper objectMapper;

    private final GitHubWebhookProjectMappingService
            projectMappingService;

    public GitHubWebhookEventProcessorService(
            ObjectMapper objectMapper,
            GitHubWebhookProjectMappingService
                    projectMappingService
    ) {
        this.objectMapper = objectMapper;
        this.projectMappingService =
                projectMappingService;
    }

    public String processEvent(
            String event,
            byte[] payload
    ) {

        if (event == null || event.isBlank()) {

            return "Missing GitHub event";
        }

        if (payload == null || payload.length == 0) {

            return "Empty webhook payload";
        }

        try {

            JsonNode root =
                    objectMapper.readTree(payload);

            String action =
                    root.has("action")
                            ? root.get("action").asText()
                            : null;

            /*
             * GitHub ping events are connection/setup events.
             * They do not require a repository-to-project mapping.
             */
            if ("ping".equals(event)) {

                return processPing(root);
            }

            /*
             * Extract the GitHub repository identity.
             */
            String repositoryFullName =
                    root.path("repository")
                            .path("full_name")
                            .asText(null);

            if (repositoryFullName == null
                    || repositoryFullName.isBlank()) {

                return "GitHub "
                        + event
                        + " event received but repository "
                        + "full_name is missing";
            }

            /*
             * Map the GitHub repository to a DevAI Hub project.
             */
            Optional<ProjectGitHubRepository> mapping =
                    projectMappingService.findMapping(
                            repositoryFullName
                    );

            if (mapping.isEmpty()) {

                return "GitHub "
                        + event
                        + " event received for repository "
                        + repositoryFullName
                        + " but no DevAI Hub project is linked";
            }

            ProjectGitHubRepository
                    projectGitHubRepository =
                    mapping.get();

            Long projectId =
                    projectGitHubRepository
                            .getProject()
                            .getId();

            /*
             * Process the actual event and append the
             * resolved DevAI Hub project information.
             */
            String eventMessage =
                    switch (event) {

                        case "push" ->
                                processPush(root);

                        case "pull_request" ->
                                processPullRequest(
                                        action,
                                        root
                                );

                        case "pull_request_review" ->
                                processPullRequestReview(
                                        action,
                                        root
                                );

                        case "issues" ->
                                processIssues(
                                        action,
                                        root
                                );

                        case "issue_comment" ->
                                processIssueComment(
                                        action,
                                        root
                                );

                        default ->
                                "GitHub event received but "
                                        + "not yet supported: "
                                        + event;
                    };

            return eventMessage
                    + " [DevAI Hub project #"
                    + projectId
                    + "]";

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Failed to process GitHub webhook event",
                    exception
            );
        }
    }

    private String processPing(
            JsonNode root
    ) {

        return "GitHub ping event processed";
    }

    private String processPush(
            JsonNode root
    ) {

        JsonNode repository =
                root.path("repository");

        String repositoryName =
                repository
                        .path("name")
                        .asText(null);

        String repositoryFullName =
                repository
                        .path("full_name")
                        .asText(null);

        String ref =
                root.path("ref")
                        .asText(null);

        String beforeSha =
                root.path("before")
                        .asText(null);

        String afterSha =
                root.path("after")
                        .asText(null);

        boolean created =
                root.path("created")
                        .asBoolean(false);

        boolean deleted =
                root.path("deleted")
                        .asBoolean(false);

        boolean forced =
                root.path("forced")
                        .asBoolean(false);

        JsonNode commits =
                root.path("commits");

        int commitCount =
                commits.isArray()
                        ? commits.size()
                        : 0;

        String pusher =
                root.path("pusher")
                        .path("name")
                        .asText(null);

        String sender =
                root.path("sender")
                        .path("login")
                        .asText(null);

        StringBuilder message =
                new StringBuilder(
                        "GitHub push event processed"
                );

        if (repositoryFullName != null
                && !repositoryFullName.isBlank()) {

            message.append(
                    " for repository "
            ).append(repositoryFullName);

        } else if (repositoryName != null
                && !repositoryName.isBlank()) {

            message.append(
                    " for repository "
            ).append(repositoryName);
        }

        if (ref != null
                && !ref.isBlank()) {

            message.append(
                    " on "
            ).append(ref);
        }

        message.append(
                        " with "
                ).append(commitCount)
                .append(" commit(s)");

        if (created) {

            message.append(
                    " [branch created]"
            );
        }

        if (deleted) {

            message.append(
                    " [branch deleted]"
            );
        }

        if (forced) {

            message.append(
                    " [forced push]"
            );
        }

        if (pusher != null
                && !pusher.isBlank()) {

            message.append(
                    " by "
            ).append(pusher);

        } else if (sender != null
                && !sender.isBlank()) {

            message.append(
                    " by "
            ).append(sender);
        }

        return message.toString();
    }

    private String processPullRequest(
            String action,
            JsonNode root
    ) {

        JsonNode pullRequest =
                root.path("pull_request");

        Long pullRequestNumber =
                extractLong(
                        root.path("number")
                );

        String title =
                pullRequest
                        .path("title")
                        .asText(null);

        String state =
                pullRequest
                        .path("state")
                        .asText(null);

        boolean draft =
                pullRequest
                        .path("draft")
                        .asBoolean(false);

        boolean merged =
                pullRequest
                        .path("merged")
                        .asBoolean(false);

        String headBranch =
                pullRequest
                        .path("head")
                        .path("ref")
                        .asText(null);

        String baseBranch =
                pullRequest
                        .path("base")
                        .path("ref")
                        .asText(null);

        String repositoryFullName =
                root.path("repository")
                        .path("full_name")
                        .asText(null);

        String authorLogin =
                pullRequest
                        .path("user")
                        .path("login")
                        .asText(null);

        String senderLogin =
                root.path("sender")
                        .path("login")
                        .asText(null);

        StringBuilder message =
                new StringBuilder(
                        "GitHub pull request event processed"
                );

        if (action != null
                && !action.isBlank()) {

            message.append(
                    ": "
            ).append(action);
        }

        if (pullRequestNumber != null) {

            message.append(
                    " #"
            ).append(pullRequestNumber);
        }

        if (repositoryFullName != null
                && !repositoryFullName.isBlank()) {

            message.append(
                    " for "
            ).append(repositoryFullName);
        }

        if (title != null
                && !title.isBlank()) {

            message.append(
                    " - "
            ).append(title);
        }

        if (headBranch != null
                && !headBranch.isBlank()
                && baseBranch != null
                && !baseBranch.isBlank()) {

            message.append(
                            " ["
                    ).append(headBranch)
                    .append(" -> ")
                    .append(baseBranch)
                    .append("]");
        }

        if (merged) {

            message.append(
                    " [merged]"
            );

        } else if (state != null
                && !state.isBlank()) {

            message.append(
                            " ["
                    ).append(state)
                    .append("]");
        }

        if (draft) {

            message.append(
                    " [draft]"
            );
        }

        if (authorLogin != null
                && !authorLogin.isBlank()) {

            message.append(
                    " by "
            ).append(authorLogin);

        } else if (senderLogin != null
                && !senderLogin.isBlank()) {

            message.append(
                    " by "
            ).append(senderLogin);
        }

        return message.toString();
    }

    private String processPullRequestReview(
            String action,
            JsonNode root
    ) {

        JsonNode review =
                root.path("com/devaihub/backend/dto/ai/review");

        JsonNode pullRequest =
                root.path("pull_request");

        Long pullRequestNumber =
                extractLong(
                        root.path("number")
                );

        Long reviewId =
                extractLong(
                        review.path("id")
                );

        String reviewState =
                review.path("state")
                        .asText(null);

        String reviewBody =
                review.path("body")
                        .asText(null);

        String reviewerLogin =
                review.path("user")
                        .path("login")
                        .asText(null);

        String pullRequestTitle =
                pullRequest.path("title")
                        .asText(null);

        String repositoryFullName =
                root.path("repository")
                        .path("full_name")
                        .asText(null);

        StringBuilder message =
                new StringBuilder(
                        "GitHub pull request review event processed"
                );

        if (action != null
                && !action.isBlank()) {

            message.append(
                    ": "
            ).append(action);
        }

        if (pullRequestNumber != null) {

            message.append(
                    " PR #"
            ).append(pullRequestNumber);
        }

        if (reviewId != null) {

            message.append(
                    " review #"
            ).append(reviewId);
        }

        if (reviewState != null
                && !reviewState.isBlank()) {

            message.append(
                            " ["
                    ).append(reviewState)
                    .append("]");
        }

        if (repositoryFullName != null
                && !repositoryFullName.isBlank()) {

            message.append(
                    " for "
            ).append(repositoryFullName);
        }

        if (pullRequestTitle != null
                && !pullRequestTitle.isBlank()) {

            message.append(
                    " - "
            ).append(pullRequestTitle);
        }

        if (reviewerLogin != null
                && !reviewerLogin.isBlank()) {

            message.append(
                    " by "
            ).append(reviewerLogin);
        }

        if (reviewBody != null
                && !reviewBody.isBlank()) {

            message.append(
                    " [review body present]"
            );
        }

        return message.toString();
    }

    private String processIssues(
            String action,
            JsonNode root
    ) {

        JsonNode issue =
                root.path("issue");

        Long issueNumber =
                extractLong(
                        issue.path("number")
                );

        Long issueId =
                extractLong(
                        issue.path("id")
                );

        String title =
                issue.path("title")
                        .asText(null);

        String state =
                issue.path("state")
                        .asText(null);

        String authorLogin =
                issue.path("user")
                        .path("login")
                        .asText(null);

        String repositoryFullName =
                root.path("repository")
                        .path("full_name")
                        .asText(null);

        JsonNode labels =
                issue.path("labels");

        int labelCount =
                labels.isArray()
                        ? labels.size()
                        : 0;

        String milestoneTitle =
                issue.path("milestone")
                        .path("title")
                        .asText(null);

        boolean locked =
                issue.path("locked")
                        .asBoolean(false);

        String senderLogin =
                root.path("sender")
                        .path("login")
                        .asText(null);

        StringBuilder message =
                new StringBuilder(
                        "GitHub issue event processed"
                );

        if (action != null
                && !action.isBlank()) {

            message.append(
                    ": "
            ).append(action);
        }

        if (issueNumber != null) {

            message.append(
                    " #"
            ).append(issueNumber);
        }

        if (issueId != null) {

            message.append(
                            " (id "
                    ).append(issueId)
                    .append(")");
        }

        if (repositoryFullName != null
                && !repositoryFullName.isBlank()) {

            message.append(
                    " for "
            ).append(repositoryFullName);
        }

        if (title != null
                && !title.isBlank()) {

            message.append(
                    " - "
            ).append(title);
        }

        if (state != null
                && !state.isBlank()) {

            message.append(
                            " ["
                    ).append(state)
                    .append("]");
        }

        if (labelCount > 0) {

            message.append(
                            " ["
                    ).append(labelCount)
                    .append(" label(s)]");
        }

        if (milestoneTitle != null
                && !milestoneTitle.isBlank()) {

            message.append(
                            " [milestone: "
                    ).append(milestoneTitle)
                    .append("]");
        }

        if (locked) {

            message.append(
                    " [locked]"
            );
        }

        if (authorLogin != null
                && !authorLogin.isBlank()) {

            message.append(
                    " by "
            ).append(authorLogin);

        } else if (senderLogin != null
                && !senderLogin.isBlank()) {

            message.append(
                    " by "
            ).append(senderLogin);
        }

        return message.toString();
    }

    private String processIssueComment(
            String action,
            JsonNode root
    ) {

        JsonNode issue =
                root.path("issue");

        JsonNode comment =
                root.path("comment");

        Long issueNumber =
                extractLong(
                        issue.path("number")
                );

        Long commentId =
                extractLong(
                        comment.path("id")
                );

        String commentBody =
                comment.path("body")
                        .asText(null);

        String commenterLogin =
                comment.path("user")
                        .path("login")
                        .asText(null);

        String issueTitle =
                issue.path("title")
                        .asText(null);

        String issueState =
                issue.path("state")
                        .asText(null);

        String repositoryFullName =
                root.path("repository")
                        .path("full_name")
                        .asText(null);

        boolean isPullRequest =
                issue.has("pull_request")
                        && !issue.path(
                        "pull_request"
                ).isMissingNode();

        StringBuilder message =
                new StringBuilder(
                        "GitHub issue comment event processed"
                );

        if (action != null
                && !action.isBlank()) {

            message.append(
                    ": "
            ).append(action);
        }

        if (issueNumber != null) {

            message.append(
                    " issue #"
            ).append(issueNumber);
        }

        if (commentId != null) {

            message.append(
                    " comment #"
            ).append(commentId);
        }

        if (repositoryFullName != null
                && !repositoryFullName.isBlank()) {

            message.append(
                    " for "
            ).append(repositoryFullName);
        }

        if (issueTitle != null
                && !issueTitle.isBlank()) {

            message.append(
                    " - "
            ).append(issueTitle);
        }

        if (issueState != null
                && !issueState.isBlank()) {

            message.append(
                            " ["
                    ).append(issueState)
                    .append("]");
        }

        if (isPullRequest) {

            message.append(
                    " [pull request comment]"
            );
        }

        if (commenterLogin != null
                && !commenterLogin.isBlank()) {

            message.append(
                    " by "
            ).append(commenterLogin);
        }

        if (commentBody != null
                && !commentBody.isBlank()) {

            message.append(
                    " [comment body present]"
            );
        }

        return message.toString();
    }

    private Long extractLong(
            JsonNode node
    ) {

        if (node == null
                || node.isMissingNode()
                || node.isNull()
                || !node.isNumber()) {

            return null;
        }

        return node.asLong();
    }
}