package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubIssueCreateRequest;
import com.devaihub.backend.dto.github.GitHubIssueResponse;
import com.devaihub.backend.dto.github.GitHubIssueUpdateRequest;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubIssueService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubIssueController {

    private final ProjectGitHubIssueService issueService;

    private final UserRepository userRepository;

    public ProjectGitHubIssueController(
            ProjectGitHubIssueService issueService,
            UserRepository userRepository
    ) {
        this.issueService = issueService;
        this.userRepository = userRepository;
    }

    @PostMapping("/issues")
    public ResponseEntity<GitHubIssueResponse> createIssue(
            @PathVariable Long projectId,
            @Valid @RequestBody GitHubIssueCreateRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                issueService.createIssue(
                        currentUser,
                        projectId,
                        request
                )
        );
    }

    @GetMapping("/issues")
    public ResponseEntity<List<GitHubIssueResponse>> getIssues(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "open") String state,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                issueService.getIssues(
                        currentUser,
                        projectId,
                        state
                )
        );
    }

    @GetMapping("/issues/{issueNumber}")
    public ResponseEntity<GitHubIssueResponse> getIssue(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                issueService.getIssue(
                        currentUser,
                        projectId,
                        issueNumber
                )
        );
    }

    @PatchMapping("/issues/{issueNumber}")
    public ResponseEntity<GitHubIssueResponse> updateIssue(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            @Valid @RequestBody GitHubIssueUpdateRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                issueService.updateIssue(
                        currentUser,
                        projectId,
                        issueNumber,
                        request
                )
        );
    }

    private User getCurrentUser(
            Authentication authentication
    ) {
        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException(
                                "Current user not found"
                        )
                );
    }
}