package com.devaihub.backend.services;

import com.devaihub.backend.dto.CreateProjectRequest;
import com.devaihub.backend.dto.ProjectDashboardResponse;
import com.devaihub.backend.dto.ProjectResponse;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.Sprint;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.User;

import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.SprintRepository;
import com.devaihub.backend.repository.TaskRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final SprintRepository sprintRepository;

    public ProjectService(
            ProjectRepository projectRepository,
            UserRepository userRepository,
            TaskRepository taskRepository,
            SprintRepository sprintRepository
    ) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.sprintRepository = sprintRepository;
    }

    public ProjectResponse createProject(
            CreateProjectRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project = new Project();

        project.setName(request.getName());
        project.setDescription(request.getDescription());
        project.setStatus(Project.ProjectStatus.PLANNING);
        project.setOwner(currentUser);

        Project savedProject =
                projectRepository.save(project);

        return new ProjectResponse(savedProject);
    }

    public List<ProjectResponse> getMyProjects() {

        User currentUser = getCurrentUser();

        return projectRepository
                .findProjectsForUser(currentUser)
                .stream()
                .map(ProjectResponse::new)
                .toList();
    }

    public ProjectResponse getProject(Long projectId) {

        User currentUser = getCurrentUser();

        Project project =
                projectRepository
                        .findProjectsForUser(currentUser)
                        .stream()
                        .filter(p -> p.getId().equals(projectId))
                        .findFirst()
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found"
                                )
                        );

        return new ProjectResponse(project);
    }

    public ProjectResponse updateProject(
            Long projectId,
            CreateProjectRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project =
                projectRepository
                        .findByIdAndOwner(
                                projectId,
                                currentUser
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found"
                                )
                        );

        project.setName(request.getName());
        project.setDescription(request.getDescription());

        if (request.getStatus() != null) {
            project.setStatus(request.getStatus());
        }
        Project updatedProject =
                projectRepository.save(project);

        return new ProjectResponse(updatedProject);
    }

    public void deleteProject(Long projectId) {

        User currentUser = getCurrentUser();

        Project project =
                projectRepository
                        .findByIdAndOwner(
                                projectId,
                                currentUser
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found"
                                )
                        );

        projectRepository.delete(project);
    }

    // =========================
    // PROJECT DASHBOARD
    // =========================

    public ProjectDashboardResponse getProjectDashboard(
            Long projectId
    ) {

        User currentUser = getCurrentUser();

        Project project =
                projectRepository
                        .findProjectsForUser(currentUser)
                        .stream()
                        .filter(p -> p.getId().equals(projectId))
                        .findFirst()
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found"
                                )
                        );

        ProjectDashboardResponse response =
                new ProjectDashboardResponse(project);

        // =========================
        // TASK STATISTICS
        // =========================

        List<Task> tasks =
                taskRepository.findByProject(project);

        response.setTotalTasks(tasks.size());

        response.setTodoTasks(
                (int) tasks.stream()
                        .filter(task ->
                                task.getStatus()
                                        == Task.TaskStatus.TODO
                        )
                        .count()
        );

        response.setInProgressTasks(
                (int) tasks.stream()
                        .filter(task ->
                                task.getStatus()
                                        == Task.TaskStatus.IN_PROGRESS
                        )
                        .count()
        );

        response.setCodeReviewTasks(
                (int) tasks.stream()
                        .filter(task ->
                                task.getStatus()
                                        == Task.TaskStatus.CODE_REVIEW
                        )
                        .count()
        );

        response.setTestingTasks(
                (int) tasks.stream()
                        .filter(task ->
                                task.getStatus()
                                        == Task.TaskStatus.TESTING
                        )
                        .count()
        );

        response.setCompletedTasks(
                (int) tasks.stream()
                        .filter(task ->
                                task.getStatus()
                                        == Task.TaskStatus.DONE
                        )
                        .count()
        );

        // =========================
        // SPRINT STATISTICS
        // =========================

        List<Sprint> sprints =
                sprintRepository.findByProject(project);

        response.setTotalSprints(sprints.size());

        response.setPlannedSprints(
                (int) sprints.stream()
                        .filter(sprint ->
                                sprint.getStatus()
                                        == Sprint.SprintStatus.PLANNED
                        )
                        .count()
        );

        response.setActiveSprints(
                (int) sprints.stream()
                        .filter(sprint ->
                                sprint.getStatus()
                                        == Sprint.SprintStatus.ACTIVE
                        )
                        .count()
        );

        response.setCompletedSprints(
                (int) sprints.stream()
                        .filter(sprint ->
                                sprint.getStatus()
                                        == Sprint.SprintStatus.COMPLETED
                        )
                        .count()
        );

        return response;
    }

    // =========================
    // CURRENT USER
    // =========================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new RuntimeException(
                    "User is not authenticated"
            );
        }

        String email =
                authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Authenticated user not found"
                        )
                );
    }
}