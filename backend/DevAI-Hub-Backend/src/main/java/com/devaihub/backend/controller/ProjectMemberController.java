package com.devaihub.backend.controller;

import com.devaihub.backend.dto.AddProjectMemberRequest;
import com.devaihub.backend.dto.ProjectMemberResponse;
import com.devaihub.backend.services.ProjectMemberService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    public ProjectMemberController(
            ProjectMemberService projectMemberService
    ) {
        this.projectMemberService = projectMemberService;
    }

    @PostMapping
    public ResponseEntity<ProjectMemberResponse> addMember(
            @PathVariable Long projectId,
            @Valid @RequestBody AddProjectMemberRequest request
    ) {

        return ResponseEntity.ok(
                projectMemberService.addMember(
                        projectId,
                        request
                )
        );
    }

    @GetMapping
    public ResponseEntity<List<ProjectMemberResponse>> getMembers(
            @PathVariable Long projectId
    ) {

        return ResponseEntity.ok(
                projectMemberService.getMembers(projectId)
        );
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<String> removeMember(
            @PathVariable Long projectId,
            @PathVariable Long userId
    ) {

        projectMemberService.removeMember(
                projectId,
                userId
        );

        return ResponseEntity.ok(
                "Project member removed successfully"
        );
    }
}