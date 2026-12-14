
package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ai.knowledge
        .KnowledgeDocumentResponse;

import com.devaihub.backend.services.KnowledgeDocumentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping(
        "/api/projects/{projectId}/knowledge/documents"
)
public class KnowledgeDocumentController {

    private final KnowledgeDocumentService documentService;

    public KnowledgeDocumentController(
            KnowledgeDocumentService documentService
    ) {

        this.documentService = documentService;
    }

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<KnowledgeDocumentResponse>
    uploadDocument(

            @PathVariable Long projectId,

            @RequestParam("file")
            MultipartFile file

    ) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        documentService.uploadDocument(
                                projectId,
                                file
                        )
                );
    }

    @GetMapping
    public ResponseEntity<List<KnowledgeDocumentResponse>>
    getDocuments(

            @PathVariable Long projectId

    ) {

        return ResponseEntity.ok(
                documentService.getDocuments(projectId)
        );
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<KnowledgeDocumentResponse>
    getDocument(

            @PathVariable Long projectId,

            @PathVariable Long documentId

    ) {

        return ResponseEntity.ok(
                documentService.getDocument(
                        projectId,
                        documentId
                )
        );
    }
}
