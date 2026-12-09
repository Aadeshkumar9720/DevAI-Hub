package com.devaihub.backend.dto;

import com.devaihub.backend.entity.TaskWatcher;

import java.time.LocalDateTime;

public class TaskWatcherResponse {

    private Long id;
    private Long userId;
    private String userName;
    private LocalDateTime createdAt;

    public TaskWatcherResponse(TaskWatcher watcher) {
        this.id = watcher.getId();
        this.userId = watcher.getUser().getId();
        this.userName = watcher.getUser().getName();
        this.createdAt = watcher.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}