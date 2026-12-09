package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public class GitHubIssueLabelsRequest {

    @NotNull
    private List<String> labels;

    public List<String> getLabels() {
        return labels;
    }

    public void setLabels(List<String> labels) {
        this.labels = labels;
    }
}