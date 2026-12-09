package com.devaihub.backend.dto;

import com.devaihub.backend.entity.TaskComment;

import java.time.LocalDateTime;

public class TaskCommentResponse {

    private Long id;
    private Long taskId;
    private Long authorId;
    private String authorName;
    private String authorEmail;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public TaskCommentResponse(TaskComment comment) {

        this.id = comment.getId();

        this.taskId = comment.getTask().getId();

        this.authorId = comment.getAuthor().getId();
        this.authorName = comment.getAuthor().getName();
        this.authorEmail = comment.getAuthor().getEmail();

        this.content = comment.getContent();

        this.createdAt = comment.getCreatedAt();
        this.updatedAt = comment.getUpdatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}