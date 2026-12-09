package com.devaihub.backend.dto.github;

import com.devaihub.backend.entity.ProjectGitHubRepository;

import java.time.LocalDateTime;

public class ProjectGitHubRepositoryResponse {

    private Long id;
    private Long projectId;
    private Long githubRepositoryId;
    private String githubRepositoryName;
    private String githubFullName;
    private String githubHtmlUrl;
    private String githubCloneUrl;
    private String githubDefaultBranch;
    private Boolean githubPrivate;
    private String githubOwnerLogin;
    private String githubOwnerAvatarUrl;
    private LocalDateTime linkedAt;
    private LocalDateTime updatedAt;

    public ProjectGitHubRepositoryResponse(
            ProjectGitHubRepository repository
    ) {
        this.id = repository.getId();
        this.projectId = repository.getProject().getId();
        this.githubRepositoryId = repository.getGithubRepositoryId();
        this.githubRepositoryName = repository.getGithubRepositoryName();
        this.githubFullName = repository.getGithubFullName();
        this.githubHtmlUrl = repository.getGithubHtmlUrl();
        this.githubCloneUrl = repository.getGithubCloneUrl();
        this.githubDefaultBranch = repository.getGithubDefaultBranch();
        this.githubPrivate = repository.getGithubPrivate();
        this.githubOwnerLogin = repository.getGithubOwnerLogin();
        this.githubOwnerAvatarUrl = repository.getGithubOwnerAvatarUrl();
        this.linkedAt = repository.getLinkedAt();
        this.updatedAt = repository.getUpdatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getGithubRepositoryId() {
        return githubRepositoryId;
    }

    public String getGithubRepositoryName() {
        return githubRepositoryName;
    }

    public String getGithubFullName() {
        return githubFullName;
    }

    public String getGithubHtmlUrl() {
        return githubHtmlUrl;
    }

    public String getGithubCloneUrl() {
        return githubCloneUrl;
    }

    public String getGithubDefaultBranch() {
        return githubDefaultBranch;
    }

    public Boolean getGithubPrivate() {
        return githubPrivate;
    }

    public String getGithubOwnerLogin() {
        return githubOwnerLogin;
    }

    public String getGithubOwnerAvatarUrl() {
        return githubOwnerAvatarUrl;
    }

    public LocalDateTime getLinkedAt() {
        return linkedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}