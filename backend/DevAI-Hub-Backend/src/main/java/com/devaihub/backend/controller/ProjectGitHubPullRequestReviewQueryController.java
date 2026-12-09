package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubPullRequestReviewResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubPullRequestReviewQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubPullRequestReviewQueryController {

    private final ProjectGitHubPullRequestReviewQueryService
            reviewQueryService;

    private final UserRepository userRepository;

    public ProjectGitHubPullRequestReviewQueryController(
            ProjectGitHubPullRequestReviewQueryService reviewQueryService,
            UserRepository userRepository
    ) {
        this.reviewQueryService = reviewQueryService;
        this.userRepository = userRepository;
    }

    @GetMapping("/pulls/{pullNumber}/reviews")
    public ResponseEntity<List<GitHubPullRequestReviewResponse>>
    getReviews(
            @PathVariable Long projectId,
            @PathVariable Long pullNumber,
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
                reviewQueryService.getReviews(
                        currentUser,
                        projectId,
                        pullNumber
                )
        );
    }
}