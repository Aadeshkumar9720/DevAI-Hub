package com.devaihub.backend.dto.github;

import com.devaihub.backend.entity.GitHubConnection;

import java.time.LocalDateTime;

public class GitHubConnectionResponse {

    private boolean connected;

    private Long githubUserId;

    private String githubLogin;

    private String githubName;

    private String githubAvatarUrl;

    private String scopes;

    private LocalDateTime connectedAt;

    private LocalDateTime accessTokenExpiresAt;

    public GitHubConnectionResponse() {
    }

    public GitHubConnectionResponse(GitHubConnection connection) {

        this.connected = true;

        this.githubUserId = connection.getGithubUserId();
        this.githubLogin = connection.getGithubLogin();
        this.githubName = connection.getGithubName();
        this.githubAvatarUrl = connection.getGithubAvatarUrl();
        this.scopes = connection.getScopes();
        this.connectedAt = connection.getConnectedAt();
        this.accessTokenExpiresAt =
                connection.getAccessTokenExpiresAt();
    }

    public boolean isConnected() {
        return connected;
    }

    public Long getGithubUserId() {
        return githubUserId;
    }

    public String getGithubLogin() {
        return githubLogin;
    }

    public String getGithubName() {
        return githubName;
    }

    public String getGithubAvatarUrl() {
        return githubAvatarUrl;
    }

    public String getScopes() {
        return scopes;
    }

    public LocalDateTime getConnectedAt() {
        return connectedAt;
    }

    public LocalDateTime getAccessTokenExpiresAt() {
        return accessTokenExpiresAt;
    }
}