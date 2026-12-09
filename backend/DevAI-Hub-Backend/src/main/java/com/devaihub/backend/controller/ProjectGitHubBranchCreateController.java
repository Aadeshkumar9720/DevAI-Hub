package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubBranchCreateRequest;
import com.devaihub.backend.dto.github.GitHubBranchCreateResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubBranchCreateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubBranchCreateController {

    private final ProjectGitHubBranchCreateService
            projectGitHubBranchCreateService;

    private final UserRepository userRepository;

    public ProjectGitHubBranchCreateController(
            ProjectGitHubBranchCreateService
                    projectGitHubBranchCreateService,
            UserRepository userRepository
    ) {
        this.projectGitHubBranchCreateService =
                projectGitHubBranchCreateService;
        this.userRepository = userRepository;
    }

    @PostMapping("/branches")
    public ResponseEntity<GitHubBranchCreateResponse>
    createBranch(
            @PathVariable Long projectId,
            @Valid @RequestBody
            GitHubBranchCreateRequest request,
            Authentication authentication
    ) {

        User currentUser =
                getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubBranchCreateService.createBranch(
                        projectId,
                        request,
                        currentUser
                )
        );
    }

    private User getCurrentUser(
            Authentication authentication
    ) {

        return userRepository.findByEmail(
                        authentication.getName()
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "Current user not found"
                        )
                );
    }
}