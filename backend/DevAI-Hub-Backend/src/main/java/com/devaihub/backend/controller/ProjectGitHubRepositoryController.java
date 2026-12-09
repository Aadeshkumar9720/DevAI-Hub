package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.LinkGitHubRepositoryRequest;
import com.devaihub.backend.dto.github.ProjectGitHubRepositoryResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubRepositoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubRepositoryController {

    private final ProjectGitHubRepositoryService
            projectGitHubRepositoryService;

    private final UserRepository userRepository;

    public ProjectGitHubRepositoryController(
            ProjectGitHubRepositoryService projectGitHubRepositoryService,
            UserRepository userRepository
    ) {
        this.projectGitHubRepositoryService =
                projectGitHubRepositoryService;
        this.userRepository = userRepository;
    }

    @PostMapping("/repository")
    public ResponseEntity<ProjectGitHubRepositoryResponse> linkRepository(
            @PathVariable Long projectId,
            @Valid @RequestBody LinkGitHubRepositoryRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubRepositoryService.linkRepository(
                        projectId,
                        request,
                        currentUser
                )
        );
    }

    @GetMapping("/repository")
    public ResponseEntity<ProjectGitHubRepositoryResponse>
    getLinkedRepository(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubRepositoryService.getLinkedRepository(
                        projectId,
                        currentUser
                )
        );
    }

    @DeleteMapping("/repository")
    public ResponseEntity<Void> unlinkRepository(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        projectGitHubRepositoryService.unlinkRepository(
                projectId,
                currentUser
        );

        return ResponseEntity.noContent().build();
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Current user not found")
                );
    }
}