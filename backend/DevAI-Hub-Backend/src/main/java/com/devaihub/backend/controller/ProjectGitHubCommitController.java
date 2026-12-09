package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubCommitResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubCommitService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubCommitController {

    private final ProjectGitHubCommitService
            projectGitHubCommitService;

    private final UserRepository userRepository;

    public ProjectGitHubCommitController(
            ProjectGitHubCommitService projectGitHubCommitService,
            UserRepository userRepository
    ) {
        this.projectGitHubCommitService =
                projectGitHubCommitService;
        this.userRepository = userRepository;
    }

    @GetMapping("/commits")
    public ResponseEntity<List<GitHubCommitResponse>> getCommits(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubCommitService.getCommits(
                        projectId,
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