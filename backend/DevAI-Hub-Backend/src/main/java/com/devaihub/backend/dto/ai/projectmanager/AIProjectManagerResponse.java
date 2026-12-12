package com.devaihub.backend.dto.ai.projectmanager;

import java.time.LocalDate;
import java.util.List;

public record AIProjectManagerResponse(
        Long projectId,
        AIProjectManagerMode mode,
        LocalDate analysisDate,
        ProjectContextResponse.Metrics metrics,
        String summary,
        List<Recommendation> recommendations,
        List<String> limitations
) {

    public record Recommendation(
            String title,
            String description,
            String priority,
            Long taskId,
            Long sprintId,
            Long suggestedAssigneeId,
            String reasoning,
            List<String> actionItems
    ) {}
}