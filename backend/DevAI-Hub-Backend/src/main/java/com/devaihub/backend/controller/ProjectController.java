package com.devaihub.backend.controller;

import com.devaihub.backend.dto.CreateProjectRequest;
import com.devaihub.backend.dto.ProjectDashboardResponse;
import com.devaihub.backend.dto.ProjectResponse;
import com.devaihub.backend.services.ProjectService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.devaihub.backend.dto.ProjectDashboardResponse;
import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(
            ProjectService projectService
    ) {
        this.projectService = projectService;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(
            @Valid @RequestBody CreateProjectRequest request
    ) {

        return ResponseEntity.ok(
                projectService.createProject(request)
        );
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getMyProjects() {

        return ResponseEntity.ok(
                projectService.getMyProjects()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProject(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                projectService.getProject(id)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponse> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody CreateProjectRequest request
    ) {

        return ResponseEntity.ok(
                projectService.updateProject(id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteProject(
            @PathVariable Long id
    ) {

        projectService.deleteProject(id);

        return ResponseEntity.ok(
                "Project deleted successfully"
        );
    }
    @GetMapping("/{projectId}/dashboard")
    public ResponseEntity<ProjectDashboardResponse> getDashboard(
            @PathVariable Long projectId
    ) {

        return ResponseEntity.ok(
                projectService.getProjectDashboard(projectId)
        );
    }
}