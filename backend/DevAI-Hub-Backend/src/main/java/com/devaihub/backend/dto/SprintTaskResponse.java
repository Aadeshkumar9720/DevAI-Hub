package com.devaihub.backend.dto;

import com.devaihub.backend.entity.Task;

import java.time.LocalDate;

public class SprintTaskResponse {

    private Long id;
    private String title;
    private String description;
    private String status;
    private String priority;
    private Long projectId;
    private Long sprintId;
    private String sprintName;
    private Long assignedToId;
    private String assignedToName;
    private LocalDate dueDate;

    public SprintTaskResponse(Task task) {

        this.id = task.getId();
        this.title = task.getTitle();
        this.description = task.getDescription();
        this.status = task.getStatus().name();
        this.priority = task.getPriority().name();

        this.projectId =
                task.getProject().getId();

        if (task.getSprint() != null) {

            this.sprintId =
                    task.getSprint().getId();

            this.sprintName =
                    task.getSprint().getName();
        }

        this.assignedToId =
                task.getAssignedTo().getId();

        this.assignedToName =
                task.getAssignedTo().getName();

        this.dueDate =
                task.getDueDate();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public String getPriority() {
        return priority;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getSprintId() {
        return sprintId;
    }

    public String getSprintName() {
        return sprintName;
    }

    public Long getAssignedToId() {
        return assignedToId;
    }

    public String getAssignedToName() {
        return assignedToName;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }
}
