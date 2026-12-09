package com.devaihub.backend.dto.github;

public class GitHubPullRequestMergeResponse {

    private boolean merged;
    private String message;
    private String sha;

    public GitHubPullRequestMergeResponse() {
    }

    public boolean isMerged() {
        return merged;
    }

    public void setMerged(boolean merged) {
        this.merged = merged;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSha() {
        return sha;
    }

    public void setSha(String sha) {
        this.sha = sha;
    }
}