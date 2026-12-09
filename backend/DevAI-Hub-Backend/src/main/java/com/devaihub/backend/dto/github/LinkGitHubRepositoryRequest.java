package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class LinkGitHubRepositoryRequest {

    @NotNull
    private Long githubRepositoryId;

    @NotBlank
    private String githubFullName;

    public Long getGithubRepositoryId() {
        return githubRepositoryId;
    }

    public void setGithubRepositoryId(Long githubRepositoryId) {
        this.githubRepositoryId = githubRepositoryId;
    }

    public String getGithubFullName() {
        return githubFullName;
    }

    public void setGithubFullName(String githubFullName) {
        this.githubFullName = githubFullName;
    }
}