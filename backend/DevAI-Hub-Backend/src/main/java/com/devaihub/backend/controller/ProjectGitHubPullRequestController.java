package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubPullRequestCreateRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubPullRequestService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubPullRequestController {

    private final ProjectGitHubPullRequestService
            projectGitHubPullRequestService;

    private final UserRepository userRepository;

    public ProjectGitHubPullRequestController(
            ProjectGitHubPullRequestService
                    projectGitHubPullRequestService,
            UserRepository userRepository
    ) {
        this.projectGitHubPullRequestService =
                projectGitHubPullRequestService;
        this.userRepository = userRepository;
    }

    @PostMapping("/pulls")
    public ResponseEntity<GitHubPullRequestResponse>
    createPullRequest(
            @PathVariable Long projectId,
            @Valid @RequestBody
            GitHubPullRequestCreateRequest request,
            Authentication authentication
    ) {

        User currentUser =
                getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubPullRequestService.createPullRequest(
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