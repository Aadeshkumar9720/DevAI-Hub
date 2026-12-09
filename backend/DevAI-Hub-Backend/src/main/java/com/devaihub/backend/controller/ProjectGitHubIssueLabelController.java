package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubIssueLabelResponse;
import com.devaihub.backend.dto.github.GitHubIssueLabelsRequest;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubIssueLabelService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubIssueLabelController {

    private final ProjectGitHubIssueLabelService labelService;
    private final UserRepository userRepository;

    public ProjectGitHubIssueLabelController(
            ProjectGitHubIssueLabelService labelService,
            UserRepository userRepository
    ) {
        this.labelService = labelService;
        this.userRepository = userRepository;
    }

    @GetMapping("/issues/{issueNumber}/labels")
    public ResponseEntity<List<GitHubIssueLabelResponse>> getLabels(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                labelService.getLabels(
                        currentUser,
                        projectId,
                        issueNumber
                )
        );
    }

    @PostMapping("/issues/{issueNumber}/labels")
    public ResponseEntity<List<GitHubIssueLabelResponse>> addLabels(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            @Valid @RequestBody GitHubIssueLabelsRequest request,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                labelService.addLabels(
                        currentUser,
                        projectId,
                        issueNumber,
                        request
                )
        );
    }

    @PutMapping("/issues/{issueNumber}/labels")
    public ResponseEntity<List<GitHubIssueLabelResponse>> replaceLabels(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            @Valid @RequestBody GitHubIssueLabelsRequest request,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                labelService.replaceLabels(
                        currentUser,
                        projectId,
                        issueNumber,
                        request
                )
        );
    }

    @DeleteMapping("/issues/{issueNumber}/labels/{labelName}")
    public ResponseEntity<Void> removeLabel(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            @PathVariable String labelName,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        labelService.removeLabel(
                currentUser,
                projectId,
                issueNumber,
                labelName
        );

        return ResponseEntity.noContent().build();
    }

    private User getCurrentUser(Authentication authentication) {

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException(
                                "Authenticated user not found"
                        )
                );
    }
}