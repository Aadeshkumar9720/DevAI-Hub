package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class GitHubIssueCreateRequest {

    @NotBlank
    private String title;

    private String description;

    private List<String> labels;

    public GitHubIssueCreateRequest() {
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

    public List<String> getLabels() {
        return labels;
    }

    public void setLabels(List<String> labels) {
        this.labels = labels;
    }
}