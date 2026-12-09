package com.devaihub.backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "project_github_repositories",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_project_github_repository_project",
                        columnNames = "project_id"
                )
        }
)
public class ProjectGitHubRepository {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "project_id",
            nullable = false,
            unique = true
    )
    private Project project;

    @Column(nullable = false)
    private Long githubRepositoryId;

    @Column(nullable = false, length = 255)
    private String githubRepositoryName;

    @Column(nullable = false, length = 500)
    private String githubFullName;

    @Column(length = 1000)
    private String githubHtmlUrl;

    @Column(length = 1000)
    private String githubCloneUrl;

    @Column(length = 255)
    private String githubDefaultBranch;

    @Column(nullable = false)
    private Boolean githubPrivate;

    @Column(length = 255)
    private String githubOwnerLogin;

    @Column(length = 1000)
    private String githubOwnerAvatarUrl;

    @Column(nullable = false)
    private LocalDateTime linkedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        linkedAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public Long getGithubRepositoryId() {
        return githubRepositoryId;
    }

    public void setGithubRepositoryId(Long githubRepositoryId) {
        this.githubRepositoryId = githubRepositoryId;
    }

    public String getGithubRepositoryName() {
        return githubRepositoryName;
    }

    public void setGithubRepositoryName(String githubRepositoryName) {
        this.githubRepositoryName = githubRepositoryName;
    }

    public String getGithubFullName() {
        return githubFullName;
    }

    public void setGithubFullName(String githubFullName) {
        this.githubFullName = githubFullName;
    }

    public String getGithubHtmlUrl() {
        return githubHtmlUrl;
    }

    public void setGithubHtmlUrl(String githubHtmlUrl) {
        this.githubHtmlUrl = githubHtmlUrl;
    }

    public String getGithubCloneUrl() {
        return githubCloneUrl;
    }

    public void setGithubCloneUrl(String githubCloneUrl) {
        this.githubCloneUrl = githubCloneUrl;
    }

    public String getGithubDefaultBranch() {
        return githubDefaultBranch;
    }

    public void setGithubDefaultBranch(String githubDefaultBranch) {
        this.githubDefaultBranch = githubDefaultBranch;
    }

    public Boolean getGithubPrivate() {
        return githubPrivate;
    }

    public void setGithubPrivate(Boolean githubPrivate) {
        this.githubPrivate = githubPrivate;
    }

    public String getGithubOwnerLogin() {
        return githubOwnerLogin;
    }

    public void setGithubOwnerLogin(String githubOwnerLogin) {
        this.githubOwnerLogin = githubOwnerLogin;
    }

    public String getGithubOwnerAvatarUrl() {
        return githubOwnerAvatarUrl;
    }

    public void setGithubOwnerAvatarUrl(String githubOwnerAvatarUrl) {
        this.githubOwnerAvatarUrl = githubOwnerAvatarUrl;
    }

    public LocalDateTime getLinkedAt() {
        return linkedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}