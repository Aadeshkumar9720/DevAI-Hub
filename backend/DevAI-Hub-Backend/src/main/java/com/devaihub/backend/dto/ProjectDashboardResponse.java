package com.devaihub.backend.dto;

import com.devaihub.backend.entity.Project;

import java.util.Map;

public class ProjectDashboardResponse {

    private Long projectId;
    private String projectName;
    private String description;
    private String status;

    private int totalTasks;
    private int todoTasks;
    private int inProgressTasks;
    private int codeReviewTasks;
    private int testingTasks;
    private int completedTasks;

    private int totalSprints;
    private int plannedSprints;
    private int activeSprints;
    private int completedSprints;

    public ProjectDashboardResponse(Project project) {

        this.projectId = project.getId();
        this.projectName = project.getName();
        this.description = project.getDescription();

        if (project.getStatus() != null) {
            this.status = project.getStatus().name();
        }
    }

    public Long getProjectId() {
        return projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public int getTotalTasks() {
        return totalTasks;
    }

    public void setTotalTasks(int totalTasks) {
        this.totalTasks = totalTasks;
    }

    public int getTodoTasks() {
        return todoTasks;
    }

    public void setTodoTasks(int todoTasks) {
        this.todoTasks = todoTasks;
    }

    public int getInProgressTasks() {
        return inProgressTasks;
    }

    public void setInProgressTasks(int inProgressTasks) {
        this.inProgressTasks = inProgressTasks;
    }

    public int getCodeReviewTasks() {
        return codeReviewTasks;
    }

    public void setCodeReviewTasks(int codeReviewTasks) {
        this.codeReviewTasks = codeReviewTasks;
    }

    public int getTestingTasks() {
        return testingTasks;
    }

    public void setTestingTasks(int testingTasks) {
        this.testingTasks = testingTasks;
    }

    public int getCompletedTasks() {
        return completedTasks;
    }

    public void setCompletedTasks(int completedTasks) {
        this.completedTasks = completedTasks;
    }

    public int getTotalSprints() {
        return totalSprints;
    }

    public void setTotalSprints(int totalSprints) {
        this.totalSprints = totalSprints;
    }

    public int getPlannedSprints() {
        return plannedSprints;
    }

    public void setPlannedSprints(int plannedSprints) {
        this.plannedSprints = plannedSprints;
    }

    public int getActiveSprints() {
        return activeSprints;
    }

    public void setActiveSprints(int activeSprints) {
        this.activeSprints = activeSprints;
    }

    public int getCompletedSprints() {
        return completedSprints;
    }

    public void setCompletedSprints(int completedSprints) {
        this.completedSprints = completedSprints;
    }
}
