package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubBranchResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubBranchService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubBranchController {

    private final ProjectGitHubBranchService
            projectGitHubBranchService;

    private final UserRepository userRepository;

    public ProjectGitHubBranchController(
            ProjectGitHubBranchService projectGitHubBranchService,
            UserRepository userRepository
    ) {
        this.projectGitHubBranchService =
                projectGitHubBranchService;
        this.userRepository = userRepository;
    }

    @GetMapping("/branches")
    public ResponseEntity<List<GitHubBranchResponse>> getBranches(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubBranchService.getBranches(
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