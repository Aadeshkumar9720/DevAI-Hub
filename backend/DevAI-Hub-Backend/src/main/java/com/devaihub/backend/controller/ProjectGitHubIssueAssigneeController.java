package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubIssueAssigneeResponse;
import com.devaihub.backend.dto.github.GitHubIssueAssigneesRequest;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubIssueAssigneeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubIssueAssigneeController {

    private final ProjectGitHubIssueAssigneeService assigneeService;
    private final UserRepository userRepository;

    public ProjectGitHubIssueAssigneeController(
            ProjectGitHubIssueAssigneeService assigneeService,
            UserRepository userRepository
    ) {
        this.assigneeService = assigneeService;
        this.userRepository = userRepository;
    }

    @GetMapping("/issues/{issueNumber}/assignees")
    public ResponseEntity<List<GitHubIssueAssigneeResponse>> getAssignees(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                assigneeService.getAssignees(
                        currentUser,
                        projectId,
                        issueNumber
                )
        );
    }

    @PostMapping("/issues/{issueNumber}/assignees")
    public ResponseEntity<List<GitHubIssueAssigneeResponse>> addAssignees(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            @Valid @RequestBody GitHubIssueAssigneesRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                assigneeService.addAssignees(
                        currentUser,
                        projectId,
                        issueNumber,
                        request
                )
        );
    }

    @PutMapping("/issues/{issueNumber}/assignees")
    public ResponseEntity<List<GitHubIssueAssigneeResponse>> replaceAssignees(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            @Valid @RequestBody GitHubIssueAssigneesRequest request,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                assigneeService.replaceAssignees(
                        currentUser,
                        projectId,
                        issueNumber,
                        request
                )
        );
    }

    @DeleteMapping("/issues/{issueNumber}/assignees/{assignee}")
    public ResponseEntity<Void> removeAssignee(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            @PathVariable String assignee,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        assigneeService.removeAssignee(
                currentUser,
                projectId,
                issueNumber,
                assignee
        );

        return ResponseEntity.noContent().build();
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException(
                                "Authenticated user not found"
                        ));
    }
}