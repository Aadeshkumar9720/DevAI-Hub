package com.devaihub.backend.services;

import com.devaihub.backend.dto.TaskAttachmentResponse;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.TaskAttachment;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.TaskAttachmentRepository;
import com.devaihub.backend.repository.TaskRepository;
import com.devaihub.backend.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Service
public class TaskAttachmentService {

    private final TaskAttachmentRepository attachmentRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectAuthorizationService authorizationService;
    private final ActivityLogService activityLogService;

    private final Path uploadDirectory =
            Paths.get("uploads/task-attachments");

    public TaskAttachmentService(
            TaskAttachmentRepository attachmentRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectAuthorizationService authorizationService,
            ActivityLogService activityLogService
    ) {
        this.attachmentRepository = attachmentRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.activityLogService = activityLogService;
    }

    // UPLOAD ATTACHMENT
    @Transactional
    public TaskAttachmentResponse uploadAttachment(
            Long projectId,
            Long taskId,
            MultipartFile file
    ) {

        User currentUser = getCurrentUser();

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "File is required"
            );
        }

        Project project = getProject(projectId);

        Task task = taskRepository
                .findByIdAndProject(taskId, project)
                .orElseThrow(() ->
                        new RuntimeException("Task not found")
                );

        // Any active project member can upload
        authorizationService.getRole(
                project,
                currentUser
        );

        try {

            Files.createDirectories(uploadDirectory);

            String originalFileName =
                    file.getOriginalFilename();

            if (originalFileName == null ||
                    originalFileName.isBlank()) {

                throw new IllegalArgumentException(
                        "Invalid file name"
                );
            }

            String safeFileName =
                    Paths.get(originalFileName)
                            .getFileName()
                            .toString();

            String storedFileName =
                    System.currentTimeMillis()
                            + "_"
                            + safeFileName;

            Path absoluteUploadDirectory =
                    uploadDirectory.toAbsolutePath().normalize();

            Files.createDirectories(absoluteUploadDirectory);

            Path targetPath =
                    absoluteUploadDirectory
                            .resolve(storedFileName)
                            .normalize();

            if (!targetPath.startsWith(absoluteUploadDirectory)) {
                throw new IllegalArgumentException(
                        "Invalid file name"
                );
            }

            Files.copy(
                    file.getInputStream(),
                    targetPath
            );

            TaskAttachment attachment =
                    new TaskAttachment();

            attachment.setFileName(safeFileName);
            attachment.setFileType(
                    file.getContentType() != null
                            ? file.getContentType()
                            : "application/octet-stream"
            );
            attachment.setFileSize(file.getSize());
            attachment.setStoragePath(
                    targetPath.toString()
            );
            attachment.setTask(task);
            attachment.setUploadedBy(currentUser);

            TaskAttachment savedAttachment =
                    attachmentRepository.save(attachment);

            activityLogService.log(
                    project,
                    currentUser,
                    "ATTACHMENT_UPLOADED",
                    "TASK_ATTACHMENT",
                    savedAttachment.getId(),
                    currentUser.getName()
                            + " uploaded attachment \""
                            + safeFileName
                            + "\" to task ID "
                            + taskId,
                    true
            );

            return new TaskAttachmentResponse(
                    savedAttachment
            );

        } catch (IOException ex) {

            throw new RuntimeException(
                    "Failed to store attachment"
            );
        }
    }

    // GET ATTACHMENTS
    public List<TaskAttachmentResponse> getAttachments(
            Long projectId,
            Long taskId
    ) {

        User currentUser = getCurrentUser();

        Project project = getProject(projectId);

        Task task = taskRepository
                .findByIdAndProject(taskId, project)
                .orElseThrow(() ->
                        new RuntimeException("Task not found")
                );

        // Any active project member can view
        authorizationService.getRole(
                project,
                currentUser
        );

        return attachmentRepository
                .findByTaskOrderByUploadedAtDesc(task)
                .stream()
                .map(TaskAttachmentResponse::new)
                .toList();
    }

    // DOWNLOAD ATTACHMENT
    public Path getAttachmentFile(
            Long projectId,
            Long taskId,
            Long attachmentId
    ) {

        User currentUser = getCurrentUser();

        Project project = getProject(projectId);

        Task task = taskRepository
                .findByIdAndProject(taskId, project)
                .orElseThrow(() ->
                        new RuntimeException("Task not found")
                );

        authorizationService.getRole(
                project,
                currentUser
        );

        TaskAttachment attachment =
                attachmentRepository
                        .findByIdAndTask(
                                attachmentId,
                                task
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Attachment not found"
                                )
                        );

        Path filePath =
                Paths.get(attachment.getStoragePath())
                        .normalize();

        if (!Files.exists(filePath)) {
            throw new RuntimeException(
                    "Attachment file not found"
            );
        }

        return filePath;
    }

    // DELETE ATTACHMENT
    @Transactional
    public void deleteAttachment(
            Long projectId,
            Long taskId,
            Long attachmentId
    ) {

        User currentUser = getCurrentUser();

        Project project = getProject(projectId);

        Task task = taskRepository
                .findByIdAndProject(taskId, project)
                .orElseThrow(() ->
                        new RuntimeException("Task not found")
                );

        TaskAttachment attachment =
                attachmentRepository
                        .findByIdAndTask(
                                attachmentId,
                                task
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Attachment not found"
                                )
                        );

        boolean isUploader =
                attachment.getUploadedBy()
                        .getId()
                        .equals(currentUser.getId());

        boolean isProjectManager =
                authorizationService.hasRole(
                        project,
                        currentUser,
                        com.devaihub.backend.entity.ProjectMember.MemberRole.PROJECT_MANAGER
                );

        if (!isUploader && !isProjectManager) {

            throw new AccessDeniedException(
                    "Only the uploader or PROJECT_MANAGER can delete attachments"
            );
        }

        String fileName =
                attachment.getFileName();

        Long deletedAttachmentId =
                attachment.getId();

        try {

            Path filePath =
                    Paths.get(
                            attachment.getStoragePath()
                    ).normalize();

            Files.deleteIfExists(filePath);

        } catch (IOException ex) {

            throw new RuntimeException(
                    "Failed to delete attachment file"
            );
        }

        attachmentRepository.delete(attachment);

        activityLogService.log(
                project,
                currentUser,
                "ATTACHMENT_DELETED",
                "TASK_ATTACHMENT",
                deletedAttachmentId,
                currentUser.getName()
                        + " deleted attachment \""
                        + fileName
                        + "\" from task ID "
                        + taskId,
                true
        );
    }

    private Project getProject(Long projectId) {

        return projectRepository
                .findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Project not found"
                        )
                );
    }

    private User getCurrentUser() {

        String email =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication()
                        .getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Current user not found"
                        )
                );
    }
}