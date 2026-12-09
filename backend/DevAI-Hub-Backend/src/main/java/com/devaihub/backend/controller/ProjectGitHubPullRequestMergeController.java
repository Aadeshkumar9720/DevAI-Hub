package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubPullRequestMergeRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestMergeResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubPullRequestMergeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubPullRequestMergeController {

    private final ProjectGitHubPullRequestMergeService
            mergeService;

    private final UserRepository userRepository;

    public ProjectGitHubPullRequestMergeController(
            ProjectGitHubPullRequestMergeService mergeService,
            UserRepository userRepository
    ) {
        this.mergeService = mergeService;
        this.userRepository = userRepository;
    }

    @PutMapping("/pulls/{pullNumber}/merge")
    public ResponseEntity<GitHubPullRequestMergeResponse>
    mergePullRequest(
            @PathVariable Long projectId,
            @PathVariable Long pullNumber,
            @Valid @RequestBody
            GitHubPullRequestMergeRequest request,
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
                mergeService.mergePullRequest(
                        currentUser,
                        projectId,
                        pullNumber,
                        request
                )
        );
    }
}