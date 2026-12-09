package com.devaihub.backend.controller;

import com.devaihub.backend.dto.CreateTaskRequest;
import com.devaihub.backend.dto.TaskResponse;
import com.devaihub.backend.dto.UpdateTaskStatusRequest;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.services.TaskService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.devaihub.backend.dto.UpdateTaskRequest;

import java.time.LocalDate;
import java.util.List;
import com.devaihub.backend.entity.Task.TaskStatus;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(
            TaskService taskService
    ) {
        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateTaskRequest request
    ) {

        return ResponseEntity.ok(
                taskService.createTask(
                        projectId,
                        request
                )
        );
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> getTasks(
            @PathVariable Long projectId
    ) {

        return ResponseEntity.ok(
                taskService.getProjectTasks(projectId)
        );
    }

    @GetMapping("/search")
    public ResponseEntity<List<TaskResponse>> searchTasks(
            @PathVariable Long projectId,
            @RequestParam String keyword
    ) {
        return ResponseEntity.ok(
                taskService.searchProjectTasks(
                        projectId,
                        keyword
                )
        );
    }

    @GetMapping("/search/filter")
    public ResponseEntity<List<TaskResponse>> searchTasksByKeywordAndStatus(
            @PathVariable Long projectId,
            @RequestParam String keyword,
            @RequestParam Task.TaskStatus status
    ) {
        return ResponseEntity.ok(
                taskService.searchProjectTasksByKeywordAndStatus(
                        projectId,
                        keyword,
                        status
                )
        );
    }
    @GetMapping("/sort/due-date")
    public ResponseEntity<List<TaskResponse>> getTasksSortedByDueDate(
            @PathVariable Long projectId
    ) {
        return ResponseEntity.ok(
                taskService.getProjectTasksSortedByDueDate(
                        projectId
                )
        );
    }

    @GetMapping("/sort/priority")
    public ResponseEntity<List<TaskResponse>> getTasksSortedByPriority(
            @PathVariable Long projectId
    ) {
        return ResponseEntity.ok(
                taskService.getProjectTasksSortedByPriority(
                        projectId
                )
        );
    }

    @GetMapping("/sort/created-at")
    public ResponseEntity<List<TaskResponse>> getTasksSortedByCreatedAt(
            @PathVariable Long projectId
    ) {
        return ResponseEntity.ok(
                taskService.getProjectTasksSortedByCreatedAt(
                        projectId
                )
        );
    }

    @GetMapping("/search/advanced")
    public ResponseEntity<List<TaskResponse>> advancedTaskSearch(
            @PathVariable Long projectId,
            @RequestParam String keyword,
            @RequestParam Task.TaskStatus status,
            @RequestParam Task.TaskPriority priority
    ) {
        return ResponseEntity.ok(
                taskService.searchProjectTasksAdvanced(
                        projectId,
                        keyword,
                        status,
                        priority
                )
        );
    }


    @GetMapping("/filter")
    public ResponseEntity<List<TaskResponse>> filterTasksByStatus(
            @PathVariable Long projectId,
            @RequestParam TaskStatus status
    ) {
        return ResponseEntity.ok(
                taskService.filterProjectTasksByStatus(
                        projectId,
                        status
                )
        );
    }

    @GetMapping("/filter/priority")
    public ResponseEntity<List<TaskResponse>> filterTasksByPriority(
            @PathVariable Long projectId,
            @RequestParam Task.TaskPriority priority
    ) {
        return ResponseEntity.ok(
                taskService.filterProjectTasksByPriority(
                        projectId,
                        priority
                )
        );
    }

    @GetMapping("/filter/assignee")
    public ResponseEntity<List<TaskResponse>> filterTasksByAssignee(
            @PathVariable Long projectId,
            @RequestParam Long userId
    ) {
        return ResponseEntity.ok(
                taskService.filterProjectTasksByAssignee(
                        projectId,
                        userId
                )
        );
    }

    @GetMapping("/filter/due-date")
    public ResponseEntity<List<TaskResponse>> filterTasksByDueDate(
            @PathVariable Long projectId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return ResponseEntity.ok(
                taskService.filterProjectTasksByDueDate(
                        projectId,
                        startDate,
                        endDate
                )
        );
    }

    @GetMapping("/filter/overdue")
    public ResponseEntity<List<TaskResponse>> getOverdueTasks(
            @PathVariable Long projectId
    ) {
        return ResponseEntity.ok(
                taskService.getOverdueProjectTasks(
                        projectId
                )
        );
    }

    @GetMapping("/filter/sprint")
    public ResponseEntity<List<TaskResponse>> filterTasksBySprint(
            @PathVariable Long projectId,
            @RequestParam Long sprintId
    ) {
        return ResponseEntity.ok(
                taskService.filterProjectTasksBySprint(
                        projectId,
                        sprintId
                )
        );
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> getTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId
    ) {

        return ResponseEntity.ok(
                taskService.getTask(
                        projectId,
                        taskId
                )
        );
    }
    @PatchMapping("/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateTaskRequest request
    ) {

        return ResponseEntity.ok(
                taskService.updateTask(
                        projectId,
                        taskId,
                        request
                )
        );
    }

    @PatchMapping("/{taskId}/status")
    public ResponseEntity<TaskResponse> updateStatus(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateTaskStatusRequest request
    ) {

        return ResponseEntity.ok(
                taskService.updateTaskStatus(
                        projectId,
                        taskId,
                        request
                )
        );
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<String> deleteTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId
    ) {

        taskService.deleteTask(
                projectId,
                taskId
        );

        return ResponseEntity.ok(
                "Task deleted successfully"
        );
    }

}
