package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubPullRequestListResponse;
import com.devaihub.backend.dto.github.GitHubPullRequestResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubPullRequestQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubPullRequestQueryController {

    private final ProjectGitHubPullRequestQueryService
            pullRequestQueryService;

    private final UserRepository userRepository;

    public ProjectGitHubPullRequestQueryController(
            ProjectGitHubPullRequestQueryService pullRequestQueryService,
            UserRepository userRepository
    ) {
        this.pullRequestQueryService = pullRequestQueryService;
        this.userRepository = userRepository;
    }

    @GetMapping("/pulls")
    public ResponseEntity<GitHubPullRequestListResponse> getPullRequests(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "open") String state,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                pullRequestQueryService.getPullRequests(
                        currentUser,
                        projectId,
                        state
                )
        );
    }

    @GetMapping("/pulls/{pullNumber}")
    public ResponseEntity<GitHubPullRequestResponse> getPullRequest(
            @PathVariable Long projectId,
            @PathVariable Long pullNumber,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                pullRequestQueryService.getPullRequest(
                        currentUser,
                        projectId,
                        pullNumber
                )
        );
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Current user not found")
                );
    }
}