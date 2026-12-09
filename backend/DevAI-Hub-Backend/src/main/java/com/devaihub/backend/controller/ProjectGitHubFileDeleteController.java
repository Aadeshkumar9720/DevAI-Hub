package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubFileDeleteRequest;
import com.devaihub.backend.dto.github.GitHubFileDeleteResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubFileDeleteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubFileDeleteController {

    private final ProjectGitHubFileDeleteService
            projectGitHubFileDeleteService;

    private final UserRepository userRepository;

    public ProjectGitHubFileDeleteController(
            ProjectGitHubFileDeleteService
                    projectGitHubFileDeleteService,
            UserRepository userRepository
    ) {
        this.projectGitHubFileDeleteService =
                projectGitHubFileDeleteService;
        this.userRepository = userRepository;
    }

    @DeleteMapping("/files/content")
    public ResponseEntity<GitHubFileDeleteResponse>
    deleteFile(
            @PathVariable Long projectId,
            @Valid @RequestBody
            GitHubFileDeleteRequest request,
            Authentication authentication
    ) {

        User currentUser =
                getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubFileDeleteService.deleteFile(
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