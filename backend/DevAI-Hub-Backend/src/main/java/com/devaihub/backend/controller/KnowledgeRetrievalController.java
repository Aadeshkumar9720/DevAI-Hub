
package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ai.knowledge.*;

import com.devaihub.backend.services
        .KnowledgeRetrievalService;

import com.devaihub.backend.services
        .KnowledgeQuestionAnswerService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        "/api/projects/{projectId}/knowledge"
)
public class KnowledgeRetrievalController {

    private final KnowledgeRetrievalService
            retrievalService;

    private final KnowledgeQuestionAnswerService
            questionAnswerService;

    public KnowledgeRetrievalController(
            KnowledgeRetrievalService retrievalService,
            KnowledgeQuestionAnswerService questionAnswerService
    ) {

        this.retrievalService = retrievalService;
        this.questionAnswerService = questionAnswerService;
    }

    @PostMapping("/search")
    public ResponseEntity<KnowledgeSearchResponse>
    search(

            @PathVariable Long projectId,

            @Valid
            @RequestBody
            KnowledgeSearchRequest request

    ) {

        return ResponseEntity.ok(
                retrievalService.search(
                        projectId,
                        request
                )
        );
    }

    @PostMapping("/ask")
    public ResponseEntity<KnowledgeAnswerResponse>
    askQuestion(

            @PathVariable Long projectId,

            @Valid
            @RequestBody
            KnowledgeQuestionRequest request

    ) {

        return ResponseEntity.ok(
                questionAnswerService.askQuestion(
                        projectId,
                        request
                )
        );
    }
}
