package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubIssueCommentCreateRequest;
import com.devaihub.backend.dto.github.GitHubIssueCommentResponse;
import com.devaihub.backend.dto.github.GitHubIssueCommentUpdateRequest;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ProjectGitHubIssueCommentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/github")
public class ProjectGitHubIssueCommentController {

    private final ProjectGitHubIssueCommentService commentService;
    private final UserRepository userRepository;

    public ProjectGitHubIssueCommentController(
            ProjectGitHubIssueCommentService commentService,
            UserRepository userRepository
    ) {
        this.commentService = commentService;
        this.userRepository = userRepository;
    }

    @PostMapping("/issues/{issueNumber}/comments")
    public ResponseEntity<GitHubIssueCommentResponse> createComment(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            @Valid @RequestBody GitHubIssueCommentCreateRequest request,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                commentService.createComment(
                        currentUser,
                        projectId,
                        issueNumber,
                        request
                )
        );
    }

    @GetMapping("/issues/{issueNumber}/comments")
    public ResponseEntity<List<GitHubIssueCommentResponse>> getComments(
            @PathVariable Long projectId,
            @PathVariable Long issueNumber,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                commentService.getComments(
                        currentUser,
                        projectId,
                        issueNumber
                )
        );
    }

    @PatchMapping("/issues/comments/{commentId}")
    public ResponseEntity<GitHubIssueCommentResponse> updateComment(
            @PathVariable Long projectId,
            @PathVariable Long commentId,
            @Valid @RequestBody GitHubIssueCommentUpdateRequest request,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        return ResponseEntity.ok(
                commentService.updateComment(
                        currentUser,
                        projectId,
                        commentId,
                        request
                )
        );
    }

    @DeleteMapping("/issues/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long projectId,
            @PathVariable Long commentId,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        commentService.deleteComment(
                currentUser,
                projectId,
                commentId
        );

        return ResponseEntity.noContent().build();
    }

    private User getCurrentUser(Authentication authentication) {

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Authenticated user not found")
                );
    }
}