package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubPullRequestResponse;
import com.devaihub.backend.dto.github.GitHubPullRequestUpdateRequest;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubPullRequestUpdateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubPullRequestUpdateController {

    private final ProjectGitHubPullRequestUpdateService
            updateService;

    private final UserRepository userRepository;

    public ProjectGitHubPullRequestUpdateController(
            ProjectGitHubPullRequestUpdateService updateService,
            UserRepository userRepository
    ) {
        this.updateService = updateService;
        this.userRepository = userRepository;
    }

    @PatchMapping("/pulls/{pullNumber}")
    public ResponseEntity<GitHubPullRequestResponse>
    updatePullRequest(
            @PathVariable Long projectId,
            @PathVariable Long pullNumber,
            @Valid @RequestBody
            GitHubPullRequestUpdateRequest request,
            Authentication authentication
    ) {

        User currentUser =
                userRepository
                        .findByEmail(authentication.getName())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Current user not found"
                                )
                        );

        return ResponseEntity.ok(
                updateService.updatePullRequest(
                        currentUser,
                        projectId,
                        pullNumber,
                        request
                )
        );
    }
}