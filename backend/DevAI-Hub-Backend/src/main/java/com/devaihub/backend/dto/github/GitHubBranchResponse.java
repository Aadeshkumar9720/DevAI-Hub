package com.devaihub.backend.dto.github;

public class GitHubBranchResponse {

    private String name;

    private String sha;

    private String commitUrl;

    private boolean protectedBranch;

    public GitHubBranchResponse() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSha() {
        return sha;
    }

    public void setSha(String sha) {
        this.sha = sha;
    }

    public String getCommitUrl() {
        return commitUrl;
    }

    public void setCommitUrl(String commitUrl) {
        this.commitUrl = commitUrl;
    }

    public boolean isProtectedBranch() {
        return protectedBranch;
    }

    public void setProtectedBranch(boolean protectedBranch) {
        this.protectedBranch = protectedBranch;
    }
}