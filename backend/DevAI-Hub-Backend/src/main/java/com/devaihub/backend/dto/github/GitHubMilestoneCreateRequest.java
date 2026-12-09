package com.devaihub.backend.dto.github;

import jakarta.validation.constraints.NotBlank;

public class GitHubMilestoneCreateRequest {

    @NotBlank
    private String title;

    private String description;

    private String state;

    private String dueOn;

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

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getDueOn() {
        return dueOn;
    }

    public void setDueOn(String dueOn) {
        this.dueOn = dueOn;
    }
}