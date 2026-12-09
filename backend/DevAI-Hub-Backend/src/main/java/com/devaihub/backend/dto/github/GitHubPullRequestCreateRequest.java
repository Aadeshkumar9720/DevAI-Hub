package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;

public class GitHubPullRequestCreateRequest {

    @NotBlank
    private String title;

    private String description;

    @NotBlank
    private String headBranch;

    @NotBlank
    private String baseBranch;

    private boolean draft;

    private boolean maintainerCanModify;

    public GitHubPullRequestCreateRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getHeadBranch() {
        return headBranch;
    }

    public void setHeadBranch(String headBranch) {
        this.headBranch = headBranch;
    }

    public String getBaseBranch() {
        return baseBranch;
    }

    public void setBaseBranch(String baseBranch) {
        this.baseBranch = baseBranch;
    }

    public boolean isDraft() {
        return draft;
    }

    public void setDraft(boolean draft) {
        this.draft = draft;
    }

    public boolean isMaintainerCanModify() {
        return maintainerCanModify;
    }

    public void setMaintainerCanModify(
            boolean maintainerCanModify
    ) {
        this.maintainerCanModify =
                maintainerCanModify;
    }
}