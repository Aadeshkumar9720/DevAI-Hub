package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubPullRequestReviewRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestReviewResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubPullRequestReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubPullRequestReviewController {

    private final ProjectGitHubPullRequestReviewService
            reviewService;

    private final UserRepository userRepository;

    public ProjectGitHubPullRequestReviewController(
            ProjectGitHubPullRequestReviewService reviewService,
            UserRepository userRepository
    ) {
        this.reviewService = reviewService;
        this.userRepository = userRepository;
    }

    @PostMapping("/pulls/{pullNumber}/reviews")
    public ResponseEntity<GitHubPullRequestReviewResponse>
    createReview(
            @PathVariable Long projectId,
            @PathVariable Long pullNumber,
            @Valid @RequestBody
            GitHubPullRequestReviewRequest request,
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
                reviewService.createReview(
                        currentUser,
                        projectId,
                        pullNumber,
                        request
                )
        );
    }
}