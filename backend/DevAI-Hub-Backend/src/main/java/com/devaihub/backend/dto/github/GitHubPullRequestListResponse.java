package com.devaihub.backend.dto.github;

import java.util.List;

public class GitHubPullRequestListResponse {

    private List<GitHubPullRequestResponse> pullRequests;
    private int page;
    private int perPage;

    public GitHubPullRequestListResponse() {
    }

    public GitHubPullRequestListResponse(
            List<GitHubPullRequestResponse> pullRequests,
            int page,
            int perPage
    ) {
        this.pullRequests = pullRequests;
        this.page = page;
        this.perPage = perPage;
    }

    public List<GitHubPullRequestResponse> getPullRequests() {
        return pullRequests;
    }

    public void setPullRequests(List<GitHubPullRequestResponse> pullRequests) {
        this.pullRequests = pullRequests;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPerPage() {
        return perPage;
    }

    public void setPerPage(int perPage) {
        this.perPage = perPage;
    }
}