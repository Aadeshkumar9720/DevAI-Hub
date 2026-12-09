package com.devaihub.backend.dto.github;

import java.time.LocalDateTime;

public class GitHubCommitResponse {

    private String sha;

    private String message;

    private String htmlUrl;

    private String authorLogin;

    private String authorAvatarUrl;

    private String authorName;

    private String authorEmail;

    private LocalDateTime authorDate;

    private String committerLogin;

    private String committerAvatarUrl;

    private String committerName;

    private String committerEmail;

    private LocalDateTime committerDate;

    private boolean verified;

    private String verificationReason;

    public GitHubCommitResponse() {
    }

    public String getSha() {
        return sha;
    }

    public void setSha(String sha) {
        this.sha = sha;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    public void setHtmlUrl(String htmlUrl) {
        this.htmlUrl = htmlUrl;
    }

    public String getAuthorLogin() {
        return authorLogin;
    }

    public void setAuthorLogin(String authorLogin) {
        this.authorLogin = authorLogin;
    }

    public String getAuthorAvatarUrl() {
        return authorAvatarUrl;
    }

    public void setAuthorAvatarUrl(String authorAvatarUrl) {
        this.authorAvatarUrl = authorAvatarUrl;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public void setAuthorEmail(String authorEmail) {
        this.authorEmail = authorEmail;
    }

    public LocalDateTime getAuthorDate() {
        return authorDate;
    }

    public void setAuthorDate(LocalDateTime authorDate) {
        this.authorDate = authorDate;
    }

    public String getCommitterLogin() {
        return committerLogin;
    }

    public void setCommitterLogin(String committerLogin) {
        this.committerLogin = committerLogin;
    }

    public String getCommitterAvatarUrl() {
        return committerAvatarUrl;
    }

    public void setCommitterAvatarUrl(String committerAvatarUrl) {
        this.committerAvatarUrl = committerAvatarUrl;
    }

    public String getCommitterName() {
        return committerName;
    }

    public void setCommitterName(String committerName) {
        this.committerName = committerName;
    }

    public String getCommitterEmail() {
        return committerEmail;
    }

    public void setCommitterEmail(String committerEmail) {
        this.committerEmail = committerEmail;
    }

    public LocalDateTime getCommitterDate() {
        return committerDate;
    }

    public void setCommitterDate(LocalDateTime committerDate) {
        this.committerDate = committerDate;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public String getVerificationReason() {
        return verificationReason;
    }

    public void setVerificationReason(String verificationReason) {
        this.verificationReason = verificationReason;
    }
}