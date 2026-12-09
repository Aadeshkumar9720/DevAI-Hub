package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubFileContentResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubFileContentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubFileContentController {

    private final ProjectGitHubFileContentService
            projectGitHubFileContentService;

    private final UserRepository userRepository;

    public ProjectGitHubFileContentController(
            ProjectGitHubFileContentService
                    projectGitHubFileContentService,
            UserRepository userRepository
    ) {
        this.projectGitHubFileContentService =
                projectGitHubFileContentService;
        this.userRepository = userRepository;
    }

    @GetMapping("/files/content")
    public ResponseEntity<GitHubFileContentResponse>
    getFileContent(
            @PathVariable Long projectId,
            @RequestParam String path,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubFileContentService.getFileContent(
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