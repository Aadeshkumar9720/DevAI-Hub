package com.devaihub.backend.dto.ai.projectmanager;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ProjectContextResponse(
        Long projectId,
        String projectName,
        String description,
        String status,
        LocalDate analysisDate,
        Metrics metrics,
        List<TaskContext> tasks,
        List<SprintContext> sprints,
        List<MemberContext> members
) {

    public record Metrics(
            int totalTasks,
            int completedTasks,
            int pendingTasks,
            int overdueTasks,
            int dueSoonTasks,
            int criticalOpenTasks,
            double completionPercentage,
            int totalSprints,
            int activeSprints,
            int completedSprints,
            int totalMembers,
            Map<String, Long> tasksByStatus,
            Map<String, Long> tasksByPriority
    ) {}

    public record TaskContext(
            Long id,
            String title,
            String description,
            String status,
            String priority,
            Long assignedToId,
            Long sprintId,
            LocalDate dueDate,
            boolean overdue
    ) {}

    public record SprintContext(
            Long id,
            String name,
            String goal,
            String status,
            LocalDate startDate,
            LocalDate endDate,
            long totalTasks,
            long completedTasks
    ) {}

    public record MemberContext(
            Long userId,
            String name,
            String role,
            long totalTasks,
            long completedTasks,
            long pendingTasks,
            long overdueTasks,
            long highPriorityTasks
    ) {}
}