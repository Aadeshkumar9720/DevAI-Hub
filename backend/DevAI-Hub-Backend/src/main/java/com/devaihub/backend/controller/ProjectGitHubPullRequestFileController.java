package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubPullRequestFileResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubPullRequestFileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubPullRequestFileController {

    private final ProjectGitHubPullRequestFileService
            pullRequestFileService;

    private final UserRepository userRepository;

    public ProjectGitHubPullRequestFileController(
            ProjectGitHubPullRequestFileService pullRequestFileService,
            UserRepository userRepository
    ) {
        this.pullRequestFileService =
                pullRequestFileService;
        this.userRepository = userRepository;
    }

    @GetMapping("/pulls/{pullNumber}/files")
    public ResponseEntity<List<GitHubPullRequestFileResponse>>
    getPullRequestFiles(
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
                pullRequestFileService.getPullRequestFiles(
                        currentUser,
                        projectId,
                        pullNumber
                )
        );
    }
}