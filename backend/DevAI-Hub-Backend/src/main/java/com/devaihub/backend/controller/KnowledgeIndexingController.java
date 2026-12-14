
package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ai.knowledge
        .KnowledgeDocumentResponse;

import com.devaihub.backend.services.KnowledgeIndexingService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        "/api/projects/{projectId}/knowledge/documents"
)
public class KnowledgeIndexingController {

    private final KnowledgeIndexingService indexingService;

    public KnowledgeIndexingController(
            KnowledgeIndexingService indexingService
    ) {

        this.indexingService = indexingService;
    }

    @PostMapping("/{documentId}/index")
    public ResponseEntity<KnowledgeDocumentResponse>
    indexDocument(

            @PathVariable Long projectId,

            @PathVariable Long documentId

    ) {

        return ResponseEntity.ok(
                indexingService.indexDocument(
                        projectId,
                        documentId
                )
        );
    }
    @PostMapping("/{documentId}/reindex")
    public ResponseEntity<KnowledgeDocumentResponse>
    reindexDocument(

            @PathVariable Long projectId,

            @PathVariable Long documentId
    ) {

        return ResponseEntity.ok(
                indexingService.indexDocument(
                        projectId,
                        documentId
                )
        );
    }
}
