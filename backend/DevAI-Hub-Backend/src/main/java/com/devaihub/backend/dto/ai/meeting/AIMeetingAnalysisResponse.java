package com.devaihub.backend.dto.ai.meeting;

import java.time.LocalDateTime;
import java.util.List;

public record AIMeetingAnalysisResponse(

        Long projectId,
        Long meetingId,
        String meetingTitle,
        LocalDateTime analyzedAt,

        String summary,

        List<String> discussionPoints,

        List<String> decisions,

        List<ActionItem> actionItems,

        List<SuggestedTask> suggestedTasks,

        List<String> risks,

        List<String> followUpRecommendations,

        List<String> limitations

) {

    public record ActionItem(

            String title,
            String description,
            String owner,
            String dueDate,
            String priority

    ) {
    }

    public record SuggestedTask(

            String title,
            String description,
            String priority,
            Long suggestedAssigneeId,
            String dueDate,
            List<String> acceptanceCriteria

    ) {
    }
}