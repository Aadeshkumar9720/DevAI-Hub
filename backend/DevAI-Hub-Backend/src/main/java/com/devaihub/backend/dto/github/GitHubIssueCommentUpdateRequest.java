package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;

public class GitHubIssueCommentUpdateRequest {

    @NotBlank
    private String body;

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}