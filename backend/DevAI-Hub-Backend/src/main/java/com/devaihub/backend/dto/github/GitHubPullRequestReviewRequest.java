package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class GitHubPullRequestReviewRequest {

    private String commitId;

    private String body;

    @NotBlank
    private String event;

    private List<GitHubPullRequestReviewCommentRequest> comments;

    public GitHubPullRequestReviewRequest() {
    }

    public String getCommitId() {
        return commitId;
    }

    public void setCommitId(String commitId) {
        this.commitId = commitId;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getEvent() {
        return event;
    }

    public void setEvent(String event) {
        this.event = event;
    }

    public List<GitHubPullRequestReviewCommentRequest> getComments() {
        return comments;
    }

    public void setComments(
            List<GitHubPullRequestReviewCommentRequest> comments
    ) {
        this.comments = comments;
    }
}