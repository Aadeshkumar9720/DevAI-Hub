package com.devaihub.backend.controller;

import com.devaihub.backend.dto.TaskAttachmentResponse;
import com.devaihub.backend.services.TaskAttachmentService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks/{taskId}/attachments")
public class TaskAttachmentController {

    private final TaskAttachmentService attachmentService;

    public TaskAttachmentController(
            TaskAttachmentService attachmentService
    ) {
        this.attachmentService = attachmentService;
    }

    // UPLOAD ATTACHMENT
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TaskAttachmentResponse> uploadAttachment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file
    ) {

        return ResponseEntity.ok(
                attachmentService.uploadAttachment(
                        projectId,
                        taskId,
                        file
                )
        );
    }

    // GET ATTACHMENTS
    @GetMapping
    public ResponseEntity<List<TaskAttachmentResponse>> getAttachments(
            @PathVariable Long projectId,
            @PathVariable Long taskId
    ) {

        return ResponseEntity.ok(
                attachmentService.getAttachments(
                        projectId,
                        taskId
                )
        );
    }

    // DOWNLOAD ATTACHMENT
    @GetMapping("/{attachmentId}")
    public ResponseEntity<Resource> downloadAttachment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long attachmentId
    ) {

        try {

            Path filePath =
                    attachmentService.getAttachmentFile(
                            projectId,
                            taskId,
                            attachmentId
                    );

            Resource resource =
                    new UrlResource(
                            filePath.toUri()
                    );

            String contentType =
                    java.nio.file.Files.probeContentType(
                            filePath
                    );

            if (contentType == null) {
                contentType =
                        MediaType.APPLICATION_OCTET_STREAM_VALUE;
            }

            return ResponseEntity.ok()
                    .contentType(
                            MediaType.parseMediaType(
                                    contentType
                            )
                    )
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition
                                    .attachment()
                                    .filename(
                                            filePath
                                                    .getFileName()
                                                    .toString()
                                    )
                                    .build()
                                    .toString()
                    )
                    .body(resource);

        } catch (Exception ex) {

            throw new RuntimeException(
                    "Failed to download attachment"
            );
        }
    }

    // DELETE ATTACHMENT
    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<String> deleteAttachment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long attachmentId
    ) {

        attachmentService.deleteAttachment(
                projectId,
                taskId,
                attachmentId
        );

        return ResponseEntity.ok(
                "Attachment deleted successfully"
        );
    }
}