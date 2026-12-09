package com.devaihub.backend.controller;

import com.devaihub.backend.dto.CreateSprintRequest;
import com.devaihub.backend.dto.SprintResponse;
import com.devaihub.backend.dto.UpdateSprintStatusRequest;
import com.devaihub.backend.services.SprintService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.devaihub.backend.dto.SprintTaskResponse;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/sprints")
public class SprintController {

    private final SprintService sprintService;

    public SprintController(
            SprintService sprintService
    ) {
        this.sprintService = sprintService;
    }

    @PostMapping
    public ResponseEntity<SprintResponse> createSprint(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateSprintRequest request
    ) {

        return ResponseEntity.ok(
                sprintService.createSprint(
                        projectId,
                        request
                )
        );
    }

    @GetMapping
    public ResponseEntity<List<SprintResponse>> getSprints(
            @PathVariable Long projectId
    ) {

        return ResponseEntity.ok(
                sprintService.getProjectSprints(
                        projectId
                )
        );
    }
    @GetMapping("/{sprintId}/kanban")
    public ResponseEntity<Map<String, List<SprintTaskResponse>>> getKanbanBoard(
            @PathVariable Long projectId,
            @PathVariable Long sprintId
    ) {

        Map<String, List<SprintTaskResponse>> board =
                sprintService.getKanbanBoard(
                        projectId,
                        sprintId
                );

        return ResponseEntity.ok(board);
    }

    @PatchMapping("/{sprintId}/status")
    public ResponseEntity<SprintResponse> updateStatus(
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @Valid @RequestBody UpdateSprintStatusRequest request
    ) {

        return ResponseEntity.ok(
                sprintService.updateStatus(
                        projectId,
                        sprintId,
                        request
                )
        );
    }

}