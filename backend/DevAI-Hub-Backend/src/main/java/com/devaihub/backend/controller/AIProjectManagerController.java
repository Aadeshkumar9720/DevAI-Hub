package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ai.projectmanager.*;
import com.devaihub.backend.services.AIProjectContextService;
import com.devaihub.backend.services.AIProjectManagerService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/ai/project-manager")
public class AIProjectManagerController {

    private final AIProjectContextService contextService;
    private final AIProjectManagerService managerService;

    public AIProjectManagerController(
            AIProjectContextService contextService,
            AIProjectManagerService managerService
    ) {

        this.contextService = contextService;
        this.managerService = managerService;
    }

    @GetMapping("/{projectId}/context")
    public ResponseEntity<ProjectContextResponse> getProjectContext(
            @PathVariable Long projectId
    ) {

        return ResponseEntity.ok(
                contextService.getProjectContext(projectId)
        );
    }

    @PostMapping("/{projectId}/{operation}")
    public ResponseEntity<AIProjectManagerResponse> execute(
            @PathVariable Long projectId,
            @PathVariable String operation,
            @Valid @RequestBody AIProjectManagerRequest request
    ) {

        AIProjectManagerMode mode = switch (operation) {

            case "analyze" ->
                    AIProjectManagerMode.PROJECT_ANALYSIS;

            case "generate-tasks" ->
                    AIProjectManagerMode.TASK_GENERATION;

            case "decompose-task" ->
                    AIProjectManagerMode.TASK_DECOMPOSITION;

            case "prioritize" ->
                    AIProjectManagerMode.TASK_PRIORITIZATION;

            case "plan-sprint" ->
                    AIProjectManagerMode.SPRINT_PLANNING;

            case "workload" ->
                    AIProjectManagerMode.WORKLOAD_ANALYSIS;

            case "allocate-tasks" ->
                    AIProjectManagerMode.TASK_ALLOCATION;

            case "risks" ->
                    AIProjectManagerMode.RISK_ANALYSIS;

            case "deadlines" ->
                    AIProjectManagerMode.DEADLINE_ANALYSIS;

            case "report" ->
                    AIProjectManagerMode.STATUS_REPORT;

            default -> throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Unsupported AI Project Manager operation."
            );
        };

        return ResponseEntity.ok(
                managerService.execute(
                        projectId,
                        mode,
                        request
                )
        );
    }
}