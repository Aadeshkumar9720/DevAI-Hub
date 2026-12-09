package com.devaihub.backend.services;

import com.devaihub.backend.dto.CreateSprintRequest;
import com.devaihub.backend.dto.SprintResponse;
import com.devaihub.backend.dto.SprintTaskResponse;
import com.devaihub.backend.dto.UpdateSprintStatusRequest;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectMember;
import com.devaihub.backend.entity.Sprint;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.User;

import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.SprintRepository;
import com.devaihub.backend.repository.TaskRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import com.devaihub.backend.entity.Notification;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
@Service
public class SprintService {

    private final SprintRepository sprintRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ProjectAuthorizationService authorizationService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;
    public SprintService(
            SprintRepository sprintRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            UserRepository userRepository,
            TaskRepository taskRepository,
            ProjectAuthorizationService authorizationService,
            ActivityLogService activityLogService,
            NotificationService notificationService
    ) {
        this.sprintRepository = sprintRepository;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.authorizationService = authorizationService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }
    @Transactional
    public SprintResponse createSprint(
            Long projectId,
            CreateSprintRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getAccessibleProject(
                        projectId,
                        currentUser
                );

        // Only Project Manager can create sprints
        if (!authorizationService.hasRole(
                project,
                currentUser,
                ProjectMember.MemberRole.PROJECT_MANAGER
        )) {
            throw new AccessDeniedException(
                    "Only PROJECT_MANAGER can create sprints"
            );
        }

        if (request.getEndDate()
                .isBefore(request.getStartDate())) {

            throw new RuntimeException(
                    "End date cannot be before start date"
            );
        }

        Sprint sprint = new Sprint();

        sprint.setName(request.getName());
        sprint.setGoal(request.getGoal());
        sprint.setStartDate(request.getStartDate());
        sprint.setEndDate(request.getEndDate());
        sprint.setStatus(
                Sprint.SprintStatus.PLANNED
        );
        sprint.setProject(project);

        Sprint saved =
                sprintRepository.save(sprint);

        activityLogService.log(
                project,
                currentUser,
                "SPRINT_CREATED",
                "SPRINT",
                saved.getId(),
                currentUser.getName()
                        + " created sprint \""
                        + saved.getName()
                        + "\"",
                true
        );

        return new SprintResponse(saved);
    }
    @Transactional
    public List<SprintResponse> getProjectSprints(
            Long projectId
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getAccessibleProject(
                        projectId,
                        currentUser
                );

        // All project members can view sprints
        return sprintRepository
                .findByProject(project)
                .stream()
                .map(SprintResponse::new)
                .toList();
    }
    @Transactional
    public SprintResponse updateStatus(
            Long projectId,
            Long sprintId,
            UpdateSprintStatusRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getAccessibleProject(
                        projectId,
                        currentUser
                );

        // =========================================================
        // AUTHORIZATION
        // ONLY PROJECT_MANAGER CAN CHANGE SPRINT STATUS
        // =========================================================

        if (!authorizationService.hasRole(
                project,
                currentUser,
                ProjectMember.MemberRole.PROJECT_MANAGER
        )) {

            throw new AccessDeniedException(
                    "Only PROJECT_MANAGER can update sprint status"
            );
        }

        Sprint sprint =
                sprintRepository
                        .findByIdAndProject(
                                sprintId,
                                project
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Sprint not found"
                                )
                        );


        // =========================================================
        // UPDATE SPRINT STATUS
        // =========================================================

        sprint.setStatus(
                request.getStatus()
        );

        Sprint updated =
                sprintRepository.save(sprint);


        // =========================================================
        // DETERMINE NOTIFICATION TYPE
        // =========================================================

        Notification.NotificationType notificationType = null;

        if (updated.getStatus() ==
                Sprint.SprintStatus.ACTIVE) {

            notificationType =
                    Notification.NotificationType.SPRINT_STARTED;

        } else if (updated.getStatus() ==
                Sprint.SprintStatus.COMPLETED) {

            notificationType =
                    Notification.NotificationType.SPRINT_COMPLETED;
        }


        // =========================================================
        // NOTIFY ACTIVE PROJECT MEMBERS
        // =========================================================

        if (notificationType != null) {

            List<ProjectMember> members =
                    memberRepository.findByProject(project);

            for (ProjectMember member : members) {

                // Only active project members receive notifications
                if (!member.isActive()) {
                    continue;
                }

                User memberUser =
                        member.getUser();

                // Do not notify the user who changed the sprint status
                if (memberUser.getId().equals(
                        currentUser.getId()
                )) {
                    continue;
                }

                notificationService.createNotification(
                        memberUser.getId(),
                        project.getId(),
                        notificationType,
                        "Sprint "
                                + updated.getStatus().name(),
                        "Sprint \""
                                + updated.getName()
                                + "\" has been changed to "
                                + updated.getStatus().name()
                                + " by "
                                + currentUser.getName()
                                + ".",
                        "SPRINT",
                        updated.getId()
                );
            }
        }


        // =========================================================
        // ACTIVITY LOG
        // =========================================================

        activityLogService.log(
                project,
                currentUser,
                "SPRINT_STATUS_CHANGED",
                "SPRINT",
                updated.getId(),
                currentUser.getName()
                        + " changed sprint \""
                        + updated.getName()
                        + "\" status to "
                        + updated.getStatus().name(),
                true
        );

        return new SprintResponse(updated);
    }
    public Map<String, List<SprintTaskResponse>> getKanbanBoard(
            Long projectId,
            Long sprintId
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getAccessibleProject(
                        projectId,
                        currentUser
                );

        Sprint sprint =
                sprintRepository
                        .findByIdAndProject(
                                sprintId,
                                project
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Sprint not found"
                                )
                        );

        // All project members can view Kanban
        List<Task> tasks =
                taskRepository.findByProject(project)
                        .stream()
                        .filter(task ->
                                task.getSprint() != null &&
                                        task.getSprint()
                                                .getId()
                                                .equals(sprint.getId())
                        )
                        .toList();

        Map<String, List<SprintTaskResponse>> board =
                new HashMap<>();

        board.put("TODO", new ArrayList<>());
        board.put("IN_PROGRESS", new ArrayList<>());
        board.put("CODE_REVIEW", new ArrayList<>());
        board.put("TESTING", new ArrayList<>());
        board.put("DONE", new ArrayList<>());

        for (Task task : tasks) {

            String status =
                    task.getStatus().name();

            board.computeIfAbsent(
                    status,
                    key -> new ArrayList<>()
            ).add(
                    new SprintTaskResponse(task)
            );
        }

        return board;
    }
    @Transactional
    private Project getAccessibleProject(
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