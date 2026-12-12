package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.projectmanager.*;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
public class AIProjectManagerService {

    private final AIProvider aiProvider;
    private final AIProjectContextService contextService;
    private final AIProjectPromptService promptService;
    private final AIProjectResponseParser responseParser;

    public AIProjectManagerService(
            AIProvider aiProvider,
            AIProjectContextService contextService,
            AIProjectPromptService promptService,
            AIProjectResponseParser responseParser
    ) {

        this.aiProvider = aiProvider;
        this.contextService = contextService;
        this.promptService = promptService;
        this.responseParser = responseParser;
    }

    public AIProjectManagerResponse execute(
            Long projectId,
            AIProjectManagerMode mode,
            AIProjectManagerRequest request
    ) {

        ProjectContextResponse context =
                contextService.getProjectContext(projectId);

        validateRequest(mode, request, context);

        String prompt = promptService.buildPrompt(
                mode,
                request,
                context
        );

        String aiResponse;

        try {
            aiResponse = aiProvider.generateResponse(prompt);
        } catch (Exception exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI service is temporarily unavailable. "
                            + "Please try again."
            );
        }

        return responseParser.parse(
                aiResponse,
                mode,
                request,
                context
        );
    }

    private void validateRequest(
            AIProjectManagerMode mode,
            AIProjectManagerRequest request,
            ProjectContextResponse context
    ) {

        if (request.taskId() != null) {

            boolean exists = context.tasks().stream()
                    .anyMatch(task -> Objects.equals(
                            task.id(),
                            request.taskId()
                    ));

            if (!exists) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Task not found in this project."
                );
            }
        }

        if (request.sprintId() != null) {

            boolean exists = context.sprints().stream()
                    .anyMatch(sprint -> Objects.equals(
                            sprint.id(),
                            request.sprintId()
                    ));

            if (!exists) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Sprint not found in this project."
                );
            }
        }

        if (mode == AIProjectManagerMode.TASK_DECOMPOSITION
                && request.taskId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Task ID is required for task decomposition."
            );
        }

        if (mode == AIProjectManagerMode.TASK_GENERATION
                && request.normalizedInstructions().isBlank()
                && (context.description() == null
                || context.description().isBlank())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide requirements for task generation."
            );
        }
    }
}