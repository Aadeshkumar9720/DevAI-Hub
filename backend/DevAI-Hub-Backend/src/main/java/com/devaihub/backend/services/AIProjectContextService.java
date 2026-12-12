package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.projectmanager.ProjectContextResponse;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectMember;
import com.devaihub.backend.entity.Sprint;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.User;

import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.SprintRepository;
import com.devaihub.backend.repository.TaskRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class AIProjectContextService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final SprintRepository sprintRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final ProjectAuthorizationService authorizationService;
    private final AIProjectMetricsService metricsService;

    public AIProjectContextService(
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            SprintRepository sprintRepository,
            ProjectMemberRepository memberRepository,
            UserRepository userRepository,
            ProjectAuthorizationService authorizationService,
            AIProjectMetricsService metricsService
    ) {

        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.sprintRepository = sprintRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.metricsService = metricsService;
    }

    @Transactional(readOnly = true)
    public ProjectContextResponse getProjectContext(Long projectId) {

        User currentUser = getCurrentUser();

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found."
                ));

        validateAccess(project, currentUser);

        LocalDate today = LocalDate.now();

        List<Task> tasks = taskRepository.findByProject(project);

        List<Sprint> sprints = sprintRepository.findByProject(project);

        List<ProjectMember> activeMembers =
                memberRepository.findByProject(project)
                        .stream()
                        .filter(ProjectMember::isActive)
                        .toList();

        List<ProjectContextResponse.TaskContext> taskContexts =
                tasks.stream()
                        .sorted(Comparator.comparing(Task::getId))
                        .map(task -> mapTask(task, today))
                        .toList();

        List<ProjectContextResponse.SprintContext> sprintContexts =
                sprints.stream()
                        .sorted(Comparator.comparing(Sprint::getId))
                        .map(sprint -> mapSprint(sprint, tasks))
                        .toList();

        List<ProjectContextResponse.MemberContext> memberContexts =
                new ArrayList<>();

        // Include the project owner exactly once.
        memberContexts.add(
                mapMember(
                        project.getOwner(),
                        "PROJECT_MANAGER",
                        tasks,
                        today
                )
        );

        for (ProjectMember member : activeMembers) {

            if (Objects.equals(
                    member.getUser().getId(),
                    project.getOwner().getId()
            )) {
                continue;
            }

            memberContexts.add(
                    mapMember(
                            member.getUser(),
                            member.getRole().name(),
                            tasks,
                            today
                    )
            );
        }

        ProjectContextResponse.Metrics metrics =
                metricsService.calculateMetrics(
                        tasks,
                        sprints,
                        memberContexts.size(),
                        today
                );

        return new ProjectContextResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus().name(),
                today,
                metrics,
                taskContexts,
                sprintContexts,
                List.copyOf(memberContexts)
        );
    }

    private void validateAccess(Project project, User user) {

        if (authorizationService.isOwner(project, user)) {
            return;
        }

        ProjectMember membership = memberRepository
                .findByProjectAndUserAndActiveTrue(project, user)
                .orElseThrow(() -> new AccessDeniedException(
                        "You do not have access to this project."
                ));

        // Management analytics are restricted to internal team members.
        if (membership.getRole() == ProjectMember.MemberRole.CLIENT) {

            throw new AccessDeniedException(
                    "AI Project Manager is not available to client members."
            );
        }
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required."
            );
        }

        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found."
                ));
    }

    private ProjectContextResponse.TaskContext mapTask(
            Task task,
            LocalDate today
    ) {

        return new ProjectContextResponse.TaskContext(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus().name(),
                task.getPriority().name(),
                task.getAssignedTo() == null
                        ? null
                        : task.getAssignedTo().getId(),
                task.getSprint() == null
                        ? null
                        : task.getSprint().getId(),
                task.getDueDate(),
                metricsService.isOverdue(task, today)
        );
    }

    private ProjectContextResponse.SprintContext mapSprint(
            Sprint sprint,
            List<Task> tasks
    ) {

        List<Task> sprintTasks = tasks.stream()
                .filter(task -> task.getSprint() != null)
                .filter(task -> Objects.equals(
                        task.getSprint().getId(),
                        sprint.getId()
                ))
                .toList();

        long completedTasks = sprintTasks.stream()
                .filter(metricsService::isCompleted)
                .count();

        return new ProjectContextResponse.SprintContext(
                sprint.getId(),
                sprint.getName(),
                sprint.getGoal(),
                sprint.getStatus().name(),
                sprint.getStartDate(),
                sprint.getEndDate(),
                sprintTasks.size(),
                completedTasks
        );
    }

    private ProjectContextResponse.MemberContext mapMember(
            User user,
            String role,
            List<Task> tasks,
            LocalDate today
    ) {

        List<Task> assignedTasks = tasks.stream()
                .filter(task -> task.getAssignedTo() != null)
                .filter(task -> Objects.equals(
                        task.getAssignedTo().getId(),
                        user.getId()
                ))
                .toList();

        long completedTasks = assignedTasks.stream()
                .filter(metricsService::isCompleted)
                .count();

        long overdueTasks = assignedTasks.stream()
                .filter(task -> metricsService.isOverdue(task, today))
                .count();

        long highPriorityTasks = assignedTasks.stream()
                .filter(task -> !metricsService.isCompleted(task))
                .filter(metricsService::isHighPriority)
                .count();

        return new ProjectContextResponse.MemberContext(
                user.getId(),
                user.getName(),
                role,
                assignedTasks.size(),
                completedTasks,
                assignedTasks.size() - completedTasks,
                overdueTasks,
                highPriorityTasks
        );
    }
}