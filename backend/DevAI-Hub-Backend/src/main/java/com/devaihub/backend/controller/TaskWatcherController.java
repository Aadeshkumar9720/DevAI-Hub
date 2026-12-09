package com.devaihub.backend.controller;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.TaskWatcher;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.TaskService;
import com.devaihub.backend.services.TaskWatcherService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.devaihub.backend.repository.ProjectMemberRepository;
import java.util.List;
import com.devaihub.backend.dto.TaskWatcherResponse;
@RestController
@RequestMapping("/api/projects/{projectId}/tasks/{taskId}/watchers")
public class TaskWatcherController {

    private final TaskService taskService;
    private final UserRepository userRepository;
    private final TaskWatcherService taskWatcherService;
    private final ProjectMemberRepository projectMemberRepository;
    public TaskWatcherController(
            TaskService taskService,
            UserRepository userRepository,
            ProjectMemberRepository projectMemberRepository,
            TaskWatcherService taskWatcherService) {

        this.taskService = taskService;
        this.userRepository = userRepository;
        this.taskWatcherService = taskWatcherService;
        this.projectMemberRepository = projectMemberRepository;
    }

    @PostMapping
    public ResponseEntity<TaskWatcherResponse> addWatcher(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestParam Long userId) {

        Task task =
                taskService.getTaskEntity(
                        projectId,
                        taskId
                );

        User user =
                userRepository
                        .findById(userId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "User not found"
                                )
                        );

        Project project =
                task.getProject();

        boolean isMember =
                projectMemberRepository
                        .existsByProjectAndUser(
                                project,
                                user
                        );

        if (!isMember) {
            throw new RuntimeException(
                    "User is not a member of this project"
            );
        }

        TaskWatcher watcher =
                taskWatcherService.addWatcher(
                        task,
                        user
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new TaskWatcherResponse(watcher));
    }

    @GetMapping
    public ResponseEntity<List<TaskWatcherResponse>> getWatchers(
            @PathVariable Long projectId,
            @PathVariable Long taskId) {

        Task task =
                taskService.getTaskEntity(
                        projectId,
                        taskId
                );

        List<TaskWatcher> watchers =
                taskWatcherService.getWatchers(task);

        List<TaskWatcherResponse> response =
                watchers.stream()
                        .map(TaskWatcherResponse::new)
                        .toList();

        return ResponseEntity.ok(response);
    }

    @DeleteMapping
    public ResponseEntity<Void> removeWatcher(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestParam Long userId) {

        Task task =
                taskService.getTaskEntity(
                        projectId,
                        taskId
                );

        User user =
                userRepository
                        .findById(userId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "User not found"
                                )
                        );

        Project project =
                task.getProject();

        boolean isMember =
                projectMemberRepository
                        .existsByProjectAndUser(
                                project,
                                user
                        );

        if (!isMember) {
            throw new RuntimeException(
                    "User is not a member of this project"
            );
        }

        taskWatcherService.removeWatcher(
                task,
                user
        );

        return ResponseEntity
                .noContent()
                .build();
    }
}