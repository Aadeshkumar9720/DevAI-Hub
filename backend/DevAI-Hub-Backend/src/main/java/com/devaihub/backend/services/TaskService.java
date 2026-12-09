package com.devaihub.backend.services;

import com.devaihub.backend.dto.CreateTaskRequest;
import com.devaihub.backend.dto.TaskResponse;
import com.devaihub.backend.dto.UpdateTaskRequest;
import com.devaihub.backend.dto.UpdateTaskStatusRequest;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectMember;
import com.devaihub.backend.entity.Sprint;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.entity.Notification;

import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.SprintRepository;
import com.devaihub.backend.repository.TaskRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.devaihub.backend.repository.TaskWatcherRepository;
import com.devaihub.backend.entity.TaskWatcher;
import com.devaihub.backend.repository.TaskCommentRepository;

import java.time.LocalDate;
import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final SprintRepository sprintRepository;
    private final ProjectAuthorizationService authorizationService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;
    private final TaskWatcherRepository taskWatcherRepository;
    private final TaskCommentRepository taskCommentRepository;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            UserRepository userRepository,
            SprintRepository sprintRepository,
            ProjectAuthorizationService authorizationService,
            ActivityLogService activityLogService,
            NotificationService notificationService,
            TaskWatcherRepository taskWatcherRepository,
            TaskCommentRepository taskCommentRepository
    ) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.sprintRepository = sprintRepository;
        this.authorizationService = authorizationService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
        this.taskWatcherRepository = taskWatcherRepository;
        this.taskCommentRepository = taskCommentRepository;
    }


    // =========================================================
    // CREATE TASK
    // PROJECT_MANAGER + DEVELOPER
    // =========================================================
    @Transactional
    public TaskResponse createTask(
            Long projectId,
            CreateTaskRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getProject(
                        projectId,
                        currentUser
                );

        ProjectMember.MemberRole role =
                authorizationService.getRole(
                        project,
                        currentUser
                );

        if (role != ProjectMember.MemberRole.PROJECT_MANAGER &&
                role != ProjectMember.MemberRole.DEVELOPER) {

            throw new AccessDeniedException(
                    "Only PROJECT_MANAGER or DEVELOPER can create tasks"
            );
        }

        Sprint sprint = null;

        if (request.getSprintId() != null) {

            sprint = sprintRepository
                    .findByIdAndProject(
                            request.getSprintId(),
                            project
                    )
                    .orElseThrow(() ->
                            new RuntimeException(
                                    "Sprint not found in this project"
                            )
                    );

            if (sprint.getStatus() !=
                    Sprint.SprintStatus.ACTIVE) {

                throw new RuntimeException(
                        "Tasks can only be added to an active sprint"
                );
            }
        }

        User assignedUser =
                userRepository
                        .findById(
                                request.getAssignedToUserId()
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Assigned user not found"
                                )
                        );

        boolean isOwner =
                project.getOwner()
                        .getId()
                        .equals(
                                assignedUser.getId()
                        );

        boolean isMember =
                memberRepository
                        .existsByProjectAndUser(
                                project,
                                assignedUser
                        );

        if (!isOwner && !isMember) {

            throw new RuntimeException(
                    "Assigned user is not a member of this project"
            );
        }

        Task task = new Task();

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setPriority(request.getPriority());
        task.setStatus(Task.TaskStatus.TODO);

        task.setProject(project);
        task.setSprint(sprint);
        task.setAssignedTo(assignedUser);
        task.setCreatedBy(currentUser);

        task.setDueDate(request.getDueDate());

        Task savedTask =
                taskRepository.save(task);


        // =====================================================
        // NOTIFY ASSIGNED USER
        // =====================================================

        if (!assignedUser.getId().equals(
                currentUser.getId())) {

            notificationService.createNotification(
                    assignedUser.getId(),
                    project.getId(),
                    Notification.NotificationType.TASK_ASSIGNED,
                    "New Task Assigned",
                    "You have been assigned task \""
                            + savedTask.getTitle()
                            + "\" by "
                            + currentUser.getName()
                            + ".",
                    "TASK",
                    savedTask.getId()
            );
        }


        // =====================================================
        // ACTIVITY LOG
        // =====================================================

        activityLogService.log(
                project,
                currentUser,
                "TASK_CREATED",
                "TASK",
                savedTask.getId(),
                currentUser.getName()
                        + " created task \""
                        + savedTask.getTitle()
                        + "\"",
                true
        );

        return new TaskResponse(savedTask);
    }


    // =========================================================
    // GET PROJECT TASKS
    // ALL PROJECT MEMBERS
    // =========================================================
    @Transactional
    public List<TaskResponse> getProjectTasks(
            Long projectId
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getProject(
                        projectId,
                        currentUser
                );

        return taskRepository
                .findByProject(project)
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> searchProjectTasks(
            Long projectId,
            String keyword
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .searchByProjectAndKeyword(
                        project,
                        keyword
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> searchProjectTasksByKeywordAndStatus(
            Long projectId,
            String keyword,
            Task.TaskStatus status
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .searchByProjectKeywordAndStatus(
                        project,
                        keyword,
                        status
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> filterProjectTasksByStatus(
            Long projectId,
            Task.TaskStatus status
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .findByProjectAndStatus(
                        project,
                        status
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> getProjectTasksSortedByDueDate(
            Long projectId
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .findByProjectOrderByDueDateAsc(project)
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> getProjectTasksSortedByPriority(
            Long projectId
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .findByProjectOrderByPriority(project)
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> getProjectTasksSortedByCreatedAt(
            Long projectId
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .findByProjectOrderByCreatedAtDesc(project)
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> searchProjectTasksAdvanced(
            Long projectId,
            String keyword,
            Task.TaskStatus status,
            Task.TaskPriority priority
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .searchByProjectKeywordStatusAndPriority(
                        project,
                        keyword,
                        status,
                        priority
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> filterProjectTasksByPriority(
            Long projectId,
            Task.TaskPriority priority
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .findByProjectAndPriority(
                        project,
                        priority
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> filterProjectTasksByAssignee(
            Long projectId,
            Long userId
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        User assignedUser = userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"
                        )
                );

        return taskRepository
                .findByProjectAndAssignedTo(
                        project,
                        assignedUser
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }
    @Transactional
    public List<TaskResponse> filterProjectTasksByDueDate(
            Long projectId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        return taskRepository
                .findByProjectAndDueDateBetween(
                        project,
                        startDate,
                        endDate
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> getOverdueProjectTasks(
            Long projectId
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        LocalDate today = LocalDate.now();

        return taskRepository
                .findOverdueTasks(
                        project,
                        today
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }

    @Transactional
    public List<TaskResponse> filterProjectTasksBySprint(
            Long projectId,
            Long sprintId
    ) {
        User currentUser = getCurrentUser();

        Project project = getProject(
                projectId,
                currentUser
        );

        Sprint sprint = sprintRepository
                .findByIdAndProject(
                        sprintId,
                        project
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "Sprint not found"
                        )
                );

        return taskRepository
                .findByProjectAndSprint(
                        project,
                        sprint
                )
                .stream()
                .map(TaskResponse::new)
                .toList();
    }



    // =========================================================
    // UPDATE TASK STATUS
    //
    // PROJECT_MANAGER → any status
    // DEVELOPER       → TODO, IN_PROGRESS, CODE_REVIEW
    // TESTER          → TESTING, DONE
    // CLIENT          → denied
    // =========================================================
    @Transactional
    public TaskResponse updateTaskStatus(
            Long projectId,
            Long taskId,
            UpdateTaskStatusRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getProject(
                        projectId,
                        currentUser
                );

        Task task =
                taskRepository
                        .findByIdAndProject(
                                taskId,
                                project
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Task not found"
                                )
                        );

        ProjectMember.MemberRole role =
                authorizationService.getRole(
                        project,
                        currentUser
                );

        Task.TaskStatus newStatus =
                request.getStatus();


        // =====================================================
        // PROJECT MANAGER
        // =====================================================

        if (role ==
                ProjectMember.MemberRole.PROJECT_MANAGER) {

            task.setStatus(newStatus);
        }


        // =====================================================
        // DEVELOPER
        // =====================================================

        else if (role ==
                ProjectMember.MemberRole.DEVELOPER) {

            if (newStatus != Task.TaskStatus.TODO &&
                    newStatus != Task.TaskStatus.IN_PROGRESS &&
                    newStatus != Task.TaskStatus.CODE_REVIEW) {

                activityLogService.log(
                        project,
                        currentUser,
                        "TASK_STATUS_CHANGE_DENIED",
                        "TASK",
                        task.getId(),
                        currentUser.getName()
                                + " was denied permission to change task \""
                                + task.getTitle()
                                + "\" status to "
                                + newStatus.name(),
                        false
                );

                throw new AccessDeniedException(
                        "DEVELOPER can only set TODO, IN_PROGRESS or CODE_REVIEW"
                );
            }

            task.setStatus(newStatus);
        }


        // =====================================================
        // TESTER
        // =====================================================

        else if (role ==
                ProjectMember.MemberRole.TESTER) {

            if (newStatus != Task.TaskStatus.TESTING &&
                    newStatus != Task.TaskStatus.DONE) {

                activityLogService.log(
                        project,
                        currentUser,
                        "TASK_STATUS_CHANGE_DENIED",
                        "TASK",
                        task.getId(),
                        currentUser.getName()
                                + " was denied permission to change task \""
                                + task.getTitle()
                                + "\" status to "
                                + newStatus.name(),
                        false
                );

                throw new AccessDeniedException(
                        "TESTER can only set TESTING or DONE"
                );
            }

            task.setStatus(newStatus);
        }


        // =====================================================
        // CLIENT
        // =====================================================

        else {

            activityLogService.log(
                    project,
                    currentUser,
                    "TASK_STATUS_CHANGE_DENIED",
                    "TASK",
                    task.getId(),
                    currentUser.getName()
                            + " was denied permission to change task \""
                            + task.getTitle()
                            + "\" status",
                    false
            );

            throw new AccessDeniedException(
                    "CLIENT cannot update task status"
            );
        }


        Task updatedTask =
                taskRepository.save(task);


        // =====================================================
        // NOTIFY ASSIGNED USER
        // =====================================================

        User assignedUser =
                updatedTask.getAssignedTo();

        if (assignedUser != null &&
                !assignedUser.getId().equals(
                        currentUser.getId())) {

            notificationService.createNotification(
                    assignedUser.getId(),
                    project.getId(),
                    Notification.NotificationType.TASK_STATUS_CHANGED,
                    "Task Status Changed",
                    "Task \""
                            + updatedTask.getTitle()
                            + "\" status was changed to "
                            + updatedTask.getStatus().name()
                            + " by "
                            + currentUser.getName()
                            + ".",
                    "TASK",
                    updatedTask.getId()
            );
        }
// =========================================================
// NOTIFY TASK WATCHERS
// =========================================================

        List<TaskWatcher> watchers =
                taskWatcherRepository.findByTask(updatedTask);

        for (TaskWatcher watcher : watchers) {

            User watcherUser =
                    watcher.getUser();

            // Do not notify the person who made the change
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
                    Notification.NotificationType.TASK_STATUS_CHANGED,
                    "Watched Task Status Changed",
                    "Watched task \""
                            + updatedTask.getTitle()
                            + "\" status was changed to "
                            + updatedTask.getStatus().name()
                            + " by "
                            + currentUser.getName()
                            + ".",
                    "TASK",
                    updatedTask.getId()
            );
        }

        // =====================================================
        // ACTIVITY LOG
        // =====================================================

        activityLogService.log(
                project,
                currentUser,
                "TASK_STATUS_CHANGED",
                "TASK",
                updatedTask.getId(),
                currentUser.getName()
                        + " changed task \""
                        + updatedTask.getTitle()
                        + "\" status to "
                        + updatedTask.getStatus().name(),
                true
        );

        return new TaskResponse(updatedTask);
    }


    // =========================================================
    // DELETE TASK
    // PROJECT_MANAGER ONLY
    // =========================================================
    @Transactional
    public void deleteTask(
            Long projectId,
            Long taskId
    ) {

        User currentUser = getCurrentUser();


        Project project =
                getProject(
                        projectId,
                        currentUser
                );


        // =========================================================
        // ONLY PROJECT MANAGER CAN DELETE TASKS
        // =========================================================

        if (!authorizationService.hasRole(
                project,
                currentUser,
                ProjectMember.MemberRole.PROJECT_MANAGER
        )) {

            activityLogService.log(
                    project,
                    currentUser,
                    "TASK_DELETE_DENIED",
                    "TASK",
                    taskId,
                    currentUser.getName()
                            + " was denied permission to delete task ID "
                            + taskId,
                    false
            );

            throw new AccessDeniedException(
                    "Only PROJECT_MANAGER can delete tasks"
            );
        }


        // =========================================================
        // FIND TASK
        // =========================================================

        Task task =
                taskRepository
                        .findByIdAndProject(
                                taskId,
                                project
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Task not found"
                                )
                        );


        // =========================================================
        // SAVE INFORMATION BEFORE DELETE
        // =========================================================

        String taskTitle =
                task.getTitle();

        Long deletedTaskId =
                task.getId();

        User assignedUser =
                task.getAssignedTo();


        // =========================================================
        // NOTIFY ASSIGNED USER
        // =========================================================

        if (assignedUser != null &&
                !assignedUser.getId().equals(
                        currentUser.getId()
                )) {

            notificationService.createNotification(
                    assignedUser.getId(),
                    project.getId(),
                    Notification.NotificationType.TASK_DELETED,
                    "Task Deleted",
                    "Task \""
                            + taskTitle
                            + "\" was deleted by "
                            + currentUser.getName()
                            + ".",
                    "TASK",
                    deletedTaskId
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

            // Do not notify the person who deleted the task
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
                    Notification.NotificationType.TASK_DELETED,
                    "Watched Task Deleted",
                    "Watched task \""
                            + taskTitle
                            + "\" was deleted by "
                            + currentUser.getName()
                            + ".",
                    "TASK",
                    deletedTaskId
            );
        }
        taskWatcherRepository.deleteByTask(task);
        taskCommentRepository.deleteByTask(task);

        // =========================================================
        // DELETE TASK
        // =========================================================

        taskRepository.delete(task);


        // =========================================================
        // ACTIVITY LOG
        // =========================================================

        activityLogService.log(
                project,
                currentUser,
                "TASK_DELETED",
                "TASK",
                deletedTaskId,
                currentUser.getName()
                        + " deleted task \""
                        + taskTitle
                        + "\"",
                true
        );
    }


    // =========================================================
    // GET TASK DETAILS
    // ALL PROJECT MEMBERS
    // =========================================================
    @Transactional
    public TaskResponse getTask(
            Long projectId,
            Long taskId
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getProject(
                        projectId,
                        currentUser
                );

        Task task =
                taskRepository
                        .findByIdAndProject(
                                taskId,
                                project
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Task not found"
                                )
                        );

        return new TaskResponse(task);
    }


    // =========================================================
    // GENERAL UPDATE TASK
    // PROJECT_MANAGER + DEVELOPER
    // =========================================================
    @Transactional
    public TaskResponse updateTask(
            Long projectId,
            Long taskId,
            UpdateTaskRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getProject(
                        projectId,
                        currentUser
                );

        ProjectMember.MemberRole role =
                authorizationService.getRole(
                        project,
                        currentUser
                );

        // =========================================================
        // AUTHORIZATION
        // PROJECT_MANAGER + DEVELOPER
        // =========================================================

        if (role != ProjectMember.MemberRole.PROJECT_MANAGER &&
                role != ProjectMember.MemberRole.DEVELOPER) {

            activityLogService.log(
                    project,
                    currentUser,
                    "TASK_UPDATE_DENIED",
                    "TASK",
                    taskId,
                    currentUser.getName()
                            + " was denied permission to update task ID "
                            + taskId,
                    false
            );

            throw new AccessDeniedException(
                    "Only PROJECT_MANAGER or DEVELOPER can update tasks"
            );
        }

        Task task =
                taskRepository
                        .findByIdAndProject(
                                taskId,
                                project
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Task not found"
                                )
                        );


        // =========================================================
        // TRACK ASSIGNMENT CHANGE
        // =========================================================

        User previousAssignedUser =
                task.getAssignedTo();

        boolean assignmentChanged = false;


        // =========================================================
        // UPDATE TITLE
        // =========================================================

        if (request.getTitle() != null) {

            task.setTitle(
                    request.getTitle()
            );
        }


        // =========================================================
        // UPDATE DESCRIPTION
        // =========================================================

        if (request.getDescription() != null) {

            task.setDescription(
                    request.getDescription()
            );
        }


        // =========================================================
        // UPDATE PRIORITY
        // =========================================================

        if (request.getPriority() != null) {

            task.setPriority(
                    request.getPriority()
            );
        }


        // =========================================================
        // UPDATE ASSIGNED USER
        // =========================================================

        if (request.getAssignedToUserId() != null) {

            User assignedUser =
                    userRepository
                            .findById(
                                    request.getAssignedToUserId()
                            )
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Assigned user not found"
                                    )
                            );

            boolean isOwner =
                    project.getOwner()
                            .getId()
                            .equals(
                                    assignedUser.getId()
                            );

            boolean isMember =
                    memberRepository
                            .existsByProjectAndUser(
                                    project,
                                    assignedUser
                            );

            if (!isOwner && !isMember) {

                throw new RuntimeException(
                        "Assigned user is not a member of this project"
                );
            }

            // Check whether the assignee actually changed
            if (previousAssignedUser == null ||
                    !previousAssignedUser.getId().equals(
                            assignedUser.getId()
                    )) {

                assignmentChanged = true;
            }

            task.setAssignedTo(
                    assignedUser
            );
        }


        // =========================================================
        // UPDATE SPRINT
        // =========================================================

        if (request.getSprintId() != null) {

            Sprint sprint =
                    sprintRepository
                            .findByIdAndProject(
                                    request.getSprintId(),
                                    project
                            )
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Sprint not found in this project"
                                    )
                            );

            if (sprint.getStatus()
                    != Sprint.SprintStatus.ACTIVE) {

                throw new RuntimeException(
                        "Tasks can only be assigned to an active sprint"
                );
            }

            task.setSprint(sprint);
        }


        // =========================================================
        // UPDATE DUE DATE
        // =========================================================

        if (request.getDueDate() != null) {

            task.setDueDate(
                    request.getDueDate()
            );
        }


        // =========================================================
        // SAVE TASK
        // =========================================================

        Task updatedTask =
                taskRepository.save(task);


        // =========================================================
        // NOTIFICATION
        // =========================================================

        User newAssignedUser =
                updatedTask.getAssignedTo();

        if (assignmentChanged) {

            // Notify the NEW assignee only
            if (newAssignedUser != null &&
                    !newAssignedUser.getId().equals(
                            currentUser.getId()
                    )) {

                notificationService.createNotification(
                        newAssignedUser.getId(),
                        project.getId(),
                        Notification.NotificationType.TASK_ASSIGNED,
                        "New Task Assigned",
                        "You have been assigned task \""
                                + updatedTask.getTitle()
                                + "\" by "
                                + currentUser.getName()
                                + ".",
                        "TASK",
                        updatedTask.getId()
                );
            }
            // =========================================================
// NOTIFY TASK WATCHERS
// =========================================================

            List<TaskWatcher> watchers =
                    taskWatcherRepository.findByTask(updatedTask);

            for (TaskWatcher watcher : watchers) {

                User watcherUser =
                        watcher.getUser();

                // Do not notify the person who made the update
                if (watcherUser.getId().equals(
                        currentUser.getId()
                )) {
                    continue;
                }

                // Avoid duplicate notification if watcher is also assignee
                if (newAssignedUser != null &&
                        watcherUser.getId().equals(
                                newAssignedUser.getId()
                        )) {
                    continue;
                }

                notificationService.createNotification(
                        watcherUser.getId(),
                        project.getId(),
                        Notification.NotificationType.TASK_UPDATED,
                        "Watched Task Updated",
                        "Watched task \""
                                + updatedTask.getTitle()
                                + "\" was updated by "
                                + currentUser.getName()
                                + ".",
                        "TASK",
                        updatedTask.getId()
                );
            }

        } else {

            // Task was updated without changing assignee
            if (newAssignedUser != null &&
                    !newAssignedUser.getId().equals(
                            currentUser.getId()
                    )) {

                notificationService.createNotification(
                        newAssignedUser.getId(),
                        project.getId(),
                        Notification.NotificationType.TASK_UPDATED,
                        "Task Updated",
                        "Task \""
                                + updatedTask.getTitle()
                                + "\" was updated by "
                                + currentUser.getName()
                                + ".",
                        "TASK",
                        updatedTask.getId()
                );
            }
        }


        // =========================================================
        // ACTIVITY LOG
        // =========================================================

        activityLogService.log(
                project,
                currentUser,
                "TASK_UPDATED",
                "TASK",
                updatedTask.getId(),
                currentUser.getName()
                        + " updated task \""
                        + updatedTask.getTitle()
                        + "\"",
                true
        );

        return new TaskResponse(updatedTask);
    }
    // =========================================================
// GET TASK ENTITY
// USED BY COLLABORATION FEATURES
// =========================================================
    @Transactional
    public Task getTaskEntity(
            Long projectId,
            Long taskId
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getProject(
                        projectId,
                        currentUser
                );

        return taskRepository
                .findByIdAndProject(
                        taskId,
                        project
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "Task not found"
                        )
                );
    }
    // =========================================================
    // GET ACCESSIBLE PROJECT
    // =========================================================
    @Transactional
    private Project getProject(
            Long projectId,
            User currentUser
    ) {

        return projectRepository
                .findByIdAndOwner(
                        projectId,
                        currentUser
                )
                .orElseGet(() -> {

                    Project project =
                            projectRepository
                                    .findById(projectId)
                                    .orElseThrow(() ->
                                            new RuntimeException(
                                                    "Project not found"
                                            )
                                    );

                    boolean member =
                            memberRepository
                                    .existsByProjectAndUser(
                                            project,
                                            currentUser
                                    );

                    if (!member) {

                        throw new AccessDeniedException(
                                "User does not have access to this project"
                        );
                    }

                    return project;
                });
    }


    // =========================================================
    // CURRENT USER
    // =========================================================
    @Transactional
    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "User is not authenticated"
            );
        }

        return userRepository
                .findByEmail(
                        authentication.getName()
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "Authenticated user not found"
                        )
                );
    }
}