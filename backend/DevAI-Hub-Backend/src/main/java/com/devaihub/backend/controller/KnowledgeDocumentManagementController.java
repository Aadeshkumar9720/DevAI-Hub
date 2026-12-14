
package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ai.knowledge.KnowledgeChunkPageResponse;
import com.devaihub.backend.services.KnowledgeDocumentManagementService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        "/api/projects/{projectId}/knowledge/documents"
)
public class KnowledgeDocumentManagementController {

    private final KnowledgeDocumentManagementService managementService;

    public KnowledgeDocumentManagementController(
            KnowledgeDocumentManagementService managementService
    ) {
        this.managementService = managementService;
    }

    @GetMapping("/{documentId}/chunks")
    public ResponseEntity<KnowledgeChunkPageResponse> getChunks(

            @PathVariable Long projectId,

            @PathVariable Long documentId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size
    ) {

        return ResponseEntity.ok(
                managementService.getChunks(
                        projectId,
                        documentId,
                        page,
                        size
                )
        );
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> deleteDocument(

            @PathVariable Long projectId,

            @PathVariable Long documentId
    ) {

        managementService.deleteDocument(
                projectId,
                documentId
        );

        return ResponseEntity.noContent().build();
    }
    @PostMapping("/{documentId}/recover")
    public ResponseEntity<Void> recoverDocument(

            @PathVariable Long projectId,

            @PathVariable Long documentId
    ) {

        managementService.recoverDocument(
                projectId,
                documentId
        );

        return ResponseEntity.noContent().build();
    }
}
