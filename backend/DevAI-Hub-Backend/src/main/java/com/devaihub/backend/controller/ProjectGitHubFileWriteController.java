package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubFileWriteRequest;
import com.devaihub.backend.dto.github.GitHubFileWriteResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubFileWriteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubFileWriteController {

    private final ProjectGitHubFileWriteService
            projectGitHubFileWriteService;

    private final UserRepository userRepository;

    public ProjectGitHubFileWriteController(
            ProjectGitHubFileWriteService
                    projectGitHubFileWriteService,
            UserRepository userRepository
    ) {
        this.projectGitHubFileWriteService =
                projectGitHubFileWriteService;
        this.userRepository = userRepository;
    }

    @PutMapping("/files/content")
    public ResponseEntity<GitHubFileWriteResponse>
    writeFile(
            @PathVariable Long projectId,
            @Valid @RequestBody
            GitHubFileWriteRequest request,
            Authentication authentication
    ) {

        User currentUser =
                getCurrentUser(authentication);

        return ResponseEntity.ok(
                projectGitHubFileWriteService.writeFile(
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