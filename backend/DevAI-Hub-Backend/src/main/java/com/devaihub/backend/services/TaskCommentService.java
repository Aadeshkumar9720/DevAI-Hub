package com.devaihub.backend.services;

import com.devaihub.backend.dto.TaskCommentRequest;
import com.devaihub.backend.dto.TaskCommentResponse;
import com.devaihub.backend.entity.*;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.TaskCommentRepository;
import com.devaihub.backend.repository.TaskRepository;
import com.devaihub.backend.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.devaihub.backend.repository.TaskWatcherRepository;

import java.util.List;

@Service
public class TaskCommentService {

    private final TaskCommentRepository taskCommentRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectAuthorizationService authorizationService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;
    private final TaskWatcherRepository taskWatcherRepository;

    public TaskCommentService(
            TaskCommentRepository taskCommentRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectAuthorizationService authorizationService,
            ActivityLogService activityLogService,
            NotificationService notificationService,
            TaskWatcherRepository taskWatcherRepository
    ) {
        this.taskCommentRepository = taskCommentRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
        this.taskWatcherRepository = taskWatcherRepository;

    }

    // CREATE COMMENT
    @Transactional
    public TaskCommentResponse createComment(
            Long projectId,
            Long taskId,
            TaskCommentRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project = getProject(projectId);

        Task task = taskRepository
                .findByIdAndProject(taskId, project)
                .orElseThrow(() ->
                        new RuntimeException("Task not found")
                );

        // Any active project member can comment
        authorizationService.getRole(
                project,
                currentUser
        );

        TaskComment comment = new TaskComment();

        comment.setTask(task);
        comment.setAuthor(currentUser);
        comment.setContent(request.getContent());

        TaskComment savedComment =
                taskCommentRepository.save(comment);
        User assignedUser = task.getAssignedTo();

        if (assignedUser != null &&
                !assignedUser.getId().equals(currentUser.getId())) {

            notificationService.createNotification(
                    assignedUser.getId(),
                    project.getId(),
                    Notification.NotificationType.COMMENT_ADDED,
                    "New Task Comment",
                    currentUser.getName()
                            + " commented on task \""
                            + task.getTitle()
                            + "\".",
                    "TASK_COMMENT",
                    savedComment.getId()
            );
        }
        // =========================================================
        // NOTIFY TASK WATCHERS
        // =========================================================

        List<TaskWatcher> watchers =
                taskWatcherRepository.findByTask(task);

        for (TaskWatcher watcher : watchers) {

            User watcherUser =
                    watcher.getUser();

            // Do not notify the person who added the comment
            if (watcherUser.getId().equals(
                    currentUser.getId()
            )) {
                continue;
            }

            // Avoid duplicate notification if watcher is also assignee
            if (assignedUser != null &&
                    watcherUser.getId().equals(
                            assignedUser.getId()
                    )) {
                continue;
            }

            notificationService.createNotification(
                    watcherUser.getId(),
                    project.getId(),
                    Notification.NotificationType.COMMENT_ADDED,
                    "New Comment on Watched Task",
                    currentUser.getName()
                            + " commented on watched task \""
                            + task.getTitle()
                            + "\".",
                    "TASK_COMMENT",
                    savedComment.getId()
            );
        }
        activityLogService.log(
                project,
                currentUser,
                "COMMENT_CREATED",
                "TASK_COMMENT",
                savedComment.getId(),
                currentUser.getName()
                        + " added a comment to task ID "
                        + taskId,
                true
        );

        return new TaskCommentResponse(savedComment);
    }

    // GET COMMENTS
    public List<TaskCommentResponse> getComments(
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

        // Any active project member can view comments
        authorizationService.getRole(
                project,
                currentUser
        );

        return taskCommentRepository
                .findByTaskOrderByCreatedAtAsc(task)
                .stream()
                .map(TaskCommentResponse::new)
                .toList();
    }

    // UPDATE COMMENT
    @Transactional
    public TaskCommentResponse updateComment(
            Long projectId,
            Long taskId,
            Long commentId,
            TaskCommentRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project = getProject(projectId);

        Task task = taskRepository
                .findByIdAndProject(taskId, project)
                .orElseThrow(() ->
                        new RuntimeException("Task not found")
                );

        TaskComment comment =
                taskCommentRepository
                        .findByIdAndTask(commentId, task)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Comment not found"
                                )
                        );

        // Only the comment author can edit it
        if (!comment.getAuthor()
                .getId()
                .equals(currentUser.getId())) {

            throw new AccessDeniedException(
                    "You can only edit your own comments"
            );
        }

        comment.setContent(request.getContent());

        TaskComment savedComment =
                taskCommentRepository.save(comment);

        activityLogService.log(
                project,
                currentUser,
                "COMMENT_UPDATED",
                "TASK_COMMENT",
                savedComment.getId(),
                currentUser.getName()
                        + " updated comment ID "
                        + savedComment.getId()
                        + " on task ID "
                        + taskId,
                true
        );

        return new TaskCommentResponse(savedComment);
    }

    // DELETE COMMENT
    @Transactional
    public void deleteComment(
            Long projectId,
            Long taskId,
            Long commentId
    ) {

        User currentUser = getCurrentUser();

        Project project = getProject(projectId);

        Task task = taskRepository
                .findByIdAndProject(taskId, project)
                .orElseThrow(() ->
                        new RuntimeException("Task not found")
                );

        TaskComment comment =
                taskCommentRepository
                        .findByIdAndTask(commentId, task)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Comment not found"
                                )
                        );

        // Comment author OR project manager can delete
        boolean isAuthor = comment.getAuthor()
                .getId()
                .equals(currentUser.getId());

        boolean isProjectManager =
                authorizationService.hasRole(
                        project,
                        currentUser,
                        com.devaihub.backend.entity.ProjectMember.MemberRole.PROJECT_MANAGER
                );

        if (!isAuthor && !isProjectManager) {

            throw new AccessDeniedException(
                    "Only the comment author or PROJECT_MANAGER can delete comments"
            );
        }

        Long deletedCommentId = comment.getId();

        taskCommentRepository.delete(comment);

        activityLogService.log(
                project,
                currentUser,
                "COMMENT_DELETED",
                "TASK_COMMENT",
                deletedCommentId,
                currentUser.getName()
                        + " deleted comment ID "
                        + deletedCommentId
                        + " from task ID "
                        + taskId,
                true
        );
    }

    // GET PROJECT
    private Project getProject(Long projectId) {

        return projectRepository
                .findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );
    }

    // GET CURRENT USER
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