package com.devaihub.backend.dto;

import com.devaihub.backend.entity.ProjectMember;

import java.time.LocalDateTime;

public class ProjectMemberResponse {

    private Long id;
    private Long userId;
    private String name;
    private String email;
    private String role;
    private boolean active;
    private LocalDateTime joinedAt;

    public ProjectMemberResponse(ProjectMember member) {

        this.id = member.getId();
        this.userId = member.getUser().getId();
        this.name = member.getUser().getName();
        this.email = member.getUser().getEmail();
        this.role = member.getRole().name();
        this.active = member.isActive();
        this.joinedAt = member.getJoinedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}