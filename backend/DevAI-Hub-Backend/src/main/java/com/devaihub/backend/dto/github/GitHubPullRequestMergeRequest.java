package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;

public class GitHubPullRequestMergeRequest {

    @NotBlank
    private String mergeMethod;

    private String commitTitle;

    private String commitMessage;

    public GitHubPullRequestMergeRequest() {
    }

    public String getMergeMethod() {
        return mergeMethod;
    }

    public void setMergeMethod(String mergeMethod) {
        this.mergeMethod = mergeMethod;
    }

    public String getCommitTitle() {
        return commitTitle;
    }

    public void setCommitTitle(String commitTitle) {
        this.commitTitle = commitTitle;
    }

    public String getCommitMessage() {
        return commitMessage;
    }

    public void setCommitMessage(String commitMessage) {
        this.commitMessage = commitMessage;
    }
}