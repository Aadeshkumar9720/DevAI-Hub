package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;

public class GitHubFileWriteRequest {

    @NotBlank
    private String path;

    @NotBlank
    private String content;

    @NotBlank
    private String commitMessage;

    private String branch;

    public GitHubFileWriteRequest() {
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCommitMessage() {
        return commitMessage;
    }

    public void setCommitMessage(String commitMessage) {
        this.commitMessage = commitMessage;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }
}