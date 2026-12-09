package com.devaihub.backend.dto.github;

public class GitHubWebhookSummaryResponse {

    private Long projectId;

    private long totalEvents;

    private long processedEvents;

    private long unprocessedEvents;

    private long pushEvents;

    private long pullRequestEvents;

    private long pullRequestReviewEvents;

    private long issueEvents;

    private long issueCommentEvents;

    public GitHubWebhookSummaryResponse() {
    }

    public GitHubWebhookSummaryResponse(
            Long projectId,
            long totalEvents,
            long processedEvents,
            long unprocessedEvents,
            long pushEvents,
            long pullRequestEvents,
            long pullRequestReviewEvents,
            long issueEvents,
            long issueCommentEvents
    ) {
        this.projectId = projectId;
        this.totalEvents = totalEvents;
        this.processedEvents = processedEvents;
        this.unprocessedEvents = unprocessedEvents;
        this.pushEvents = pushEvents;
        this.pullRequestEvents = pullRequestEvents;
        this.pullRequestReviewEvents = pullRequestReviewEvents;
        this.issueEvents = issueEvents;
        this.issueCommentEvents = issueCommentEvents;
    }

    public Long getProjectId() {
        return projectId;
    }

    public long getTotalEvents() {
        return totalEvents;
    }

    public long getProcessedEvents() {
        return processedEvents;
    }

    public long getUnprocessedEvents() {
        return unprocessedEvents;
    }

    public long getPushEvents() {
        return pushEvents;
    }

    public long getPullRequestEvents() {
        return pullRequestEvents;
    }

    public long getPullRequestReviewEvents() {
        return pullRequestReviewEvents;
    }

    public long getIssueEvents() {
        return issueEvents;
    }

    public long getIssueCommentEvents() {
        return issueCommentEvents;
    }
}