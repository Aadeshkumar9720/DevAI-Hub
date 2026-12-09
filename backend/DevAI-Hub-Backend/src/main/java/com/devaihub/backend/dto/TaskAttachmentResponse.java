package com.devaihub.backend.dto;

import com.devaihub.backend.entity.TaskAttachment;

import java.time.LocalDateTime;

public class TaskAttachmentResponse {

    private Long id;
    private Long taskId;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private Long uploadedById;
    private String uploadedByName;
    private String uploadedByEmail;
    private LocalDateTime uploadedAt;

    public TaskAttachmentResponse(TaskAttachment attachment) {

        this.id = attachment.getId();

        this.taskId = attachment.getTask().getId();

        this.fileName = attachment.getFileName();
        this.fileType = attachment.getFileType();
        this.fileSize = attachment.getFileSize();

        this.uploadedById =
                attachment.getUploadedBy().getId();

        this.uploadedByName =
                attachment.getUploadedBy().getName();

        this.uploadedByEmail =
                attachment.getUploadedBy().getEmail();

        this.uploadedAt =
                attachment.getUploadedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFileType() {
        return fileType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public Long getUploadedById() {
        return uploadedById;
    }

    public String getUploadedByName() {
        return uploadedByName;
    }

    public String getUploadedByEmail() {
        return uploadedByEmail;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}