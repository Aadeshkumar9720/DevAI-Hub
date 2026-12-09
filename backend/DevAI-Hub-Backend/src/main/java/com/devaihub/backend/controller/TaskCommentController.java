package com.devaihub.backend.controller;

import com.devaihub.backend.dto.TaskCommentRequest;
import com.devaihub.backend.dto.TaskCommentResponse;
import com.devaihub.backend.services.TaskCommentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks/{taskId}/comments")
public class TaskCommentController {

    private final TaskCommentService taskCommentService;

    public TaskCommentController(
            TaskCommentService taskCommentService
    ) {
        this.taskCommentService = taskCommentService;
    }

    // CREATE COMMENT
    @PostMapping
    public ResponseEntity<TaskCommentResponse> createComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskCommentRequest request
    ) {

        return ResponseEntity.ok(
                taskCommentService.createComment(
                        projectId,
                        taskId,
                        request
                )
        );
    }

    // GET COMMENTS
    @GetMapping
    public ResponseEntity<List<TaskCommentResponse>> getComments(
            @PathVariable Long projectId,
            @PathVariable Long taskId
    ) {

        return ResponseEntity.ok(
                taskCommentService.getComments(
                        projectId,
                        taskId
                )
        );
    }

    // UPDATE COMMENT
    @PatchMapping("/{commentId}")
    public ResponseEntity<TaskCommentResponse> updateComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            @Valid @RequestBody TaskCommentRequest request
    ) {

        return ResponseEntity.ok(
                taskCommentService.updateComment(
                        projectId,
                        taskId,
                        commentId,
                        request
                )
        );
    }

    // DELETE COMMENT
    @DeleteMapping("/{commentId}")
    public ResponseEntity<String> deleteComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long commentId
    ) {

        taskCommentService.deleteComment(
                projectId,
                taskId,
                commentId
        );

        return ResponseEntity.ok(
                "Comment deleted successfully"
        );
    }
}