package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.projectmanager.ProjectContextResponse;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.Sprint;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AIProjectMetricsService {

    public boolean isCompleted(Task task) {
        return task.getStatus() == Task.TaskStatus.DONE;
    }

    public boolean isOverdue(Task task, LocalDate today) {

        return !isCompleted(task)
                && task.getDueDate() != null
                && task.getDueDate().isBefore(today);
    }

    public boolean isDueSoon(Task task, LocalDate today) {

        return !isCompleted(task)
                && task.getDueDate() != null
                && !task.getDueDate().isBefore(today)
                && !task.getDueDate().isAfter(today.plusDays(7));
    }

    public boolean isHighPriority(Task task) {

        return task.getPriority() == Task.TaskPriority.HIGH
                || task.getPriority() == Task.TaskPriority.CRITICAL;
    }

    public ProjectContextResponse.Metrics calculateMetrics(
            List<Task> tasks,
            List<Sprint> sprints,
            int totalMembers,
            LocalDate today
    ) {

        int totalTasks = tasks.size();

        int completedTasks = (int) tasks.stream()
                .filter(this::isCompleted)
                .count();

        int pendingTasks = totalTasks - completedTasks;

        int overdueTasks = (int) tasks.stream()
                .filter(task -> isOverdue(task, today))
                .count();

        int dueSoonTasks = (int) tasks.stream()
                .filter(task -> isDueSoon(task, today))
                .count();

        int criticalOpenTasks = (int) tasks.stream()
                .filter(task -> !isCompleted(task))
                .filter(task ->
                        task.getPriority() == Task.TaskPriority.CRITICAL)
                .count();

        double completionPercentage = totalTasks == 0
                ? 0.0
                : Math.round(
                completedTasks * 10000.0 / totalTasks
        ) / 100.0;

        int activeSprints = (int) sprints.stream()
                .filter(sprint ->
                        sprint.getStatus() == Sprint.SprintStatus.ACTIVE)
                .count();

        int completedSprints = (int) sprints.stream()
                .filter(sprint ->
                        sprint.getStatus() == Sprint.SprintStatus.COMPLETED)
                .count();

        Map<String, Long> tasksByStatus = new LinkedHashMap<>();

        for (Task.TaskStatus status : Task.TaskStatus.values()) {

            tasksByStatus.put(
                    status.name(),
                    tasks.stream()
                            .filter(task -> task.getStatus() == status)
                            .count()
            );
        }

        Map<String, Long> tasksByPriority = new LinkedHashMap<>();

        for (Task.TaskPriority priority : Task.TaskPriority.values()) {

            tasksByPriority.put(
                    priority.name(),
                    tasks.stream()
                            .filter(task -> task.getPriority() == priority)
                            .count()
            );
        }

        return new ProjectContextResponse.Metrics(
                totalTasks,
                completedTasks,
                pendingTasks,
                overdueTasks,
                dueSoonTasks,
                criticalOpenTasks,
                completionPercentage,
                sprints.size(),
                activeSprints,
                completedSprints,
                totalMembers,
                tasksByStatus,
                tasksByPriority
        );
    }
}