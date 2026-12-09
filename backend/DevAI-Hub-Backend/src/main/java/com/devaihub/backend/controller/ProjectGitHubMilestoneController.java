package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubMilestoneCreateRequest;
import com.devaihub.backend.dto.github.GitHubMilestoneResponse;
import com.devaihub.backend.dto.github.GitHubMilestoneUpdateRequest;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubMilestoneService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubMilestoneController {

    private final ProjectGitHubMilestoneService milestoneService;
    private final UserRepository userRepository;

    public ProjectGitHubMilestoneController(
            ProjectGitHubMilestoneService milestoneService,
            UserRepository userRepository
    ) {
        this.milestoneService = milestoneService;
        this.userRepository = userRepository;
    }

    @PostMapping("/milestones")
    public ResponseEntity<GitHubMilestoneResponse> createMilestone(
            @PathVariable Long projectId,
            @Valid @RequestBody GitHubMilestoneCreateRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.status(201).body(
                milestoneService.createMilestone(
                        currentUser,
                        projectId,
                        request
                )
        );
    }

    @GetMapping("/milestones")
    public ResponseEntity<List<GitHubMilestoneResponse>> getMilestones(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "open") String state,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                milestoneService.getMilestones(
                        currentUser,
                        projectId,
                        state
                )
        );
    }

    @GetMapping("/milestones/{milestoneNumber}")
    public ResponseEntity<GitHubMilestoneResponse> getMilestone(
            @PathVariable Long projectId,
            @PathVariable Long milestoneNumber,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                milestoneService.getMilestone(
                        currentUser,
                        projectId,
                        milestoneNumber
                )
        );
    }

    @PatchMapping("/milestones/{milestoneNumber}")
    public ResponseEntity<GitHubMilestoneResponse> updateMilestone(
            @PathVariable Long projectId,
            @PathVariable Long milestoneNumber,
            @RequestBody GitHubMilestoneUpdateRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                milestoneService.updateMilestone(
                        currentUser,
                        projectId,
                        milestoneNumber,
                        request
                )
        );
    }

    @DeleteMapping("/milestones/{milestoneNumber}")
    public ResponseEntity<Void> deleteMilestone(
            @PathVariable Long projectId,
            @PathVariable Long milestoneNumber,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        milestoneService.deleteMilestone(
                currentUser,
                projectId,
                milestoneNumber
        );

        return ResponseEntity.noContent().build();
    }

    private User getCurrentUser(
            Authentication authentication
    ) {
        return userRepository.findByEmail(
                        authentication.getName()
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "Authenticated user not found"
                        ));
    }
}