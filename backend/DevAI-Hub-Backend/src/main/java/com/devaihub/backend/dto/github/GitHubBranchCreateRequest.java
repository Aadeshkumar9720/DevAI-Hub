package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;

public class GitHubBranchCreateRequest {

    @NotBlank
    private String branchName;

    @NotBlank
    private String sourceBranch;


    public GitHubBranchCreateRequest() {
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getSourceBranch() {
        return sourceBranch;
    }

    public void setSourceBranch(String sourceBranch) {
        this.sourceBranch = sourceBranch;
    }
}