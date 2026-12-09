package com.devaihub.backend.dto;

import com.devaihub.backend.entity.Sprint;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class SprintResponse {

    private Long id;
    private String name;
    private String goal;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private Long projectId;
    private LocalDateTime createdAt;

    public SprintResponse(Sprint sprint) {

        this.id = sprint.getId();
        this.name = sprint.getName();
        this.goal = sprint.getGoal();
        this.startDate = sprint.getStartDate();
        this.endDate = sprint.getEndDate();
        this.status = sprint.getStatus().name();
        this.projectId = sprint.getProject().getId();
        this.createdAt = sprint.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getGoal() {
        return goal;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public String getStatus() {
        return status;
    }

    public Long getProjectId() {
        return projectId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
