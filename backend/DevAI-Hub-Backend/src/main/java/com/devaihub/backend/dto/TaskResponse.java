package com.devaihub.backend.dto;

import com.devaihub.backend.entity.Task;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class TaskResponse {

    private Long id;
    private String title;
    private String description;
    private String status;
    private String priority;

    private Long projectId;

    private Long assignedToId;
    private String assignedToName;

    private Long createdById;
    private String createdByName;

    private LocalDate dueDate;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Long sprintId;
    private String sprintName;

    public TaskResponse(Task task) {

        this.id = task.getId();
        this.title = task.getTitle();
        this.description = task.getDescription();

        this.status = task.getStatus().name();
        this.priority = task.getPriority().name();

        this.projectId = task.getProject().getId();
        if (task.getSprint() != null) {
            this.sprintId = task.getSprint().getId();
            this.sprintName = task.getSprint().getName();
        }
        this.assignedToId =
                task.getAssignedTo().getId();

        this.assignedToName =
                task.getAssignedTo().getName();

        this.createdById =
                task.getCreatedBy().getId();

        this.createdByName =
                task.getCreatedBy().getName();

        this.dueDate = task.getDueDate();

        this.createdAt = task.getCreatedAt();
        this.updatedAt = task.getUpdatedAt();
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

    public Long getAssignedToId() {
        return assignedToId;
    }

    public String getAssignedToName() {
        return assignedToName;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    public Long getSprintId() {
        return sprintId;
    }

    public String getSprintName() {
        return sprintName;
    }
}
