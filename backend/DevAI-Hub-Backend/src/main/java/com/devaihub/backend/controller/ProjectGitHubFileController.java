package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubFileResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubFileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubFileController {

    private final ProjectGitHubFileService
            projectGitHubFileService;

    private final UserRepository userRepository;

    public ProjectGitHubFileController(
            ProjectGitHubFileService projectGitHubFileService,
            UserRepository userRepository
    ) {
        this.projectGitHubFileService =
                projectGitHubFileService;
        this.userRepository = userRepository;
    }

    @GetMapping("/files")
    public ResponseEntity<List<GitHubFileResponse>> getFiles(
            @PathVariable Long projectId,
            @RequestParam(required = false) String path,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubFileService.getFiles(
                        projectId,
                        path,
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