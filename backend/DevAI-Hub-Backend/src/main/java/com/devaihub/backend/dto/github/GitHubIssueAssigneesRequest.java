package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public class GitHubIssueAssigneesRequest {

    @NotNull
    private List<String> assignees;

    public List<String> getAssignees() {
        return assignees;
    }

    public void setAssignees(List<String> assignees) {
        this.assignees = assignees;
    }
}