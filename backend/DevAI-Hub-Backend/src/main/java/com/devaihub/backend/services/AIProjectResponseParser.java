package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.projectmanager.*;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.Objects;

@Service
public class AIProjectResponseParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Set<String> VALID_PRIORITIES =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    public record ParsedResponse(
            String summary,
            List<AIProjectManagerResponse.Recommendation>
            recommendations,
            List<String> limitations
    ) {}

    public AIProjectManagerResponse parse(
            String rawResponse,
            AIProjectManagerMode mode,
            AIProjectManagerRequest request,
            ProjectContextResponse context
    ) {

        if (rawResponse == null || rawResponse.isBlank()) {
            throw invalidResponse();
        }

        if (rawResponse.length() > 200000) {
            throw invalidResponse();
        }

        String json = rawResponse.trim();

        if (json.startsWith("```")) {
            json = json.replaceFirst(
                    "^```(?:json)?\\s*", ""
            ).replaceFirst("\\s*```$", "").trim();
        }

        ParsedResponse parsed;

        try {
            parsed = objectMapper.readValue(
                    json,
                    ParsedResponse.class
            );
        } catch (Exception exception) {
            throw invalidResponse();
        }

        if (parsed == null
                || !validText(parsed.summary(), 20000)
                || parsed.recommendations() == null
                || parsed.recommendations().size()
                > request.suggestionLimit()) {

            throw invalidResponse();
        }

        for (var recommendation : parsed.recommendations()) {

            validateRecommendation(
                    recommendation,
                    mode,
                    request,
                    context
            );
        }

        List<String> limitations =
                parsed.limitations() == null
                        ? List.of()
                        : parsed.limitations();

        if (limitations.size() > 20
                || limitations.stream().anyMatch(
                text -> !validText(text, 3000))) {
            throw invalidResponse();
        }

        return new AIProjectManagerResponse(
                context.projectId(),
                mode,
                context.analysisDate(),
                context.metrics(),
                parsed.summary(),
                List.copyOf(parsed.recommendations()),
                List.copyOf(limitations)
        );
    }

    private void validateRecommendation(
            AIProjectManagerResponse.Recommendation item,
            AIProjectManagerMode mode,
            AIProjectManagerRequest request,
            ProjectContextResponse context
    ) {

        if (item == null
                || !validText(item.title(), 255)
                || !validText(item.description(), 5000)
                || !validText(item.reasoning(), 5000)
                || item.priority() == null
                || !VALID_PRIORITIES.contains(item.priority())
                || item.actionItems() == null
                || item.actionItems().size() > 20
                || item.actionItems().stream().anyMatch(
                text -> !validText(text, 2000))) {

            throw invalidResponse();
        }

        if (item.taskId() != null
                && context.tasks().stream().noneMatch(
                task -> Objects.equals(
                        task.id(), item.taskId()))) {

            throw invalidResponse();
        }

        if (item.sprintId() != null
                && context.sprints().stream().noneMatch(
                sprint -> Objects.equals(
                        sprint.id(), item.sprintId()))) {

            throw invalidResponse();
        }

        if (item.suggestedAssigneeId() != null
                && context.members().stream().noneMatch(
                member -> Objects.equals(
                        member.userId(),
                        item.suggestedAssigneeId())
                        && !"CLIENT".equals(member.role()))) {

            throw invalidResponse();
        }

        if (mode == AIProjectManagerMode.TASK_GENERATION
                && item.taskId() != null) {

            throw invalidResponse();
        }

        if (mode == AIProjectManagerMode.TASK_DECOMPOSITION
                && !Objects.equals(
                request.taskId(), item.taskId())) {

            throw invalidResponse();
        }

        if (mode == AIProjectManagerMode.TASK_PRIORITIZATION
                || mode == AIProjectManagerMode.TASK_ALLOCATION) {

            boolean validTask = context.tasks().stream()
                    .anyMatch(task ->
                            Objects.equals(task.id(), item.taskId())
                                    && !"DONE".equals(task.status()));

            if (!validTask) {
                throw invalidResponse();
            }
        }

        if (mode == AIProjectManagerMode.TASK_ALLOCATION
                && item.suggestedAssigneeId() == null) {

            throw invalidResponse();
        }
    }

    private boolean validText(String text, int maxLength) {

        return text != null
                && !text.isBlank()
                && text.length() <= maxLength;
    }

    private ResponseStatusException invalidResponse() {

        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "AI returned an invalid project management "
                        + "response. Please try again."
        );
    }
}