
package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.knowledge
        .KnowledgeDocumentResponse;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class KnowledgeIndexingService {

    private final AIProjectContextService contextService;

    private final KnowledgeDocumentService documentService;

    private final KnowledgeChunkingService chunkingService;

    private final KnowledgeEmbeddingService embeddingService;

    private final KnowledgeIndexPersistenceService
            persistenceService;

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    private final KnowledgeIndexOperationRegistry operationRegistry;

    public KnowledgeIndexingService(
            AIProjectContextService contextService,
            KnowledgeDocumentService documentService,
            KnowledgeChunkingService chunkingService,
            KnowledgeEmbeddingService embeddingService,
            KnowledgeIndexPersistenceService persistenceService,
            KnowledgeIndexOperationRegistry operationRegistry
    ) {

        this.contextService = contextService;
        this.documentService = documentService;
        this.chunkingService = chunkingService;
        this.embeddingService = embeddingService;
        this.persistenceService = persistenceService;
        this.operationRegistry = operationRegistry;
    }


    public KnowledgeDocumentResponse indexDocument(
            Long projectId,
            Long documentId
    ) {

        contextService.getProjectContext(projectId);

        operationRegistry.acquire(
                projectId,
                documentId
        );

        try {

            KnowledgeIndexPersistenceService.IndexingInput
                    input = persistenceService.beginIndexing(
                    projectId,
                    documentId
            );

            try {

                KnowledgeTextExtractionService.ExtractedDocument
                        extractedDocument =
                        restoreExtractedDocument(input);

                List<KnowledgeChunkingService.TextChunk> chunks =
                        chunkingService.createChunks(
                                extractedDocument
                        );

                List<String> contents = chunks
                        .stream()
                        .map(
                                KnowledgeChunkingService
                                        .TextChunk::content
                        )
                        .toList();

                List<double[]> embeddings =
                        embeddingService.embedDocuments(contents);

                // Recheck project access before saving vectors.
                contextService.getProjectContext(projectId);

                persistenceService.completeIndexing(
                        projectId,
                        documentId,
                        input.version(),
                        chunks,
                        embeddings
                );

            } catch (Exception exception) {

                String reason =
                        exception instanceof ResponseStatusException
                                ? ((ResponseStatusException)
                                exception).getReason()
                                : "Document indexing failed.";

                persistenceService.markFailed(
                        projectId,
                        documentId,
                        input.version(),
                        reason
                );

                if (exception instanceof ResponseStatusException
                        responseException) {

                    throw responseException;
                }

                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Document indexing failed."
                );
            }

            return documentService.getDocument(
                    projectId,
                    documentId
            );

        } finally {

            operationRegistry.release(
                    projectId,
                    documentId
            );
        }
    }


    private KnowledgeTextExtractionService.ExtractedDocument
    restoreExtractedDocument(
            KnowledgeIndexPersistenceService.IndexingInput input
    ) {

        List<KnowledgeTextExtractionService.TextSection>
                sections;

        String sourceJson = input.sourceSectionsJson();

        if (sourceJson == null || sourceJson.isBlank()) {

            // Compatibility with documents uploaded
            // before source metadata was introduced.
            sections = List.of(
                    new KnowledgeTextExtractionService
                            .TextSection(
                            null,
                            input.extractedText()
                    )
            );

        } else {

            try {

                sections = objectMapper.readValue(
                        sourceJson,
                        new TypeReference<
                                List<KnowledgeTextExtractionService
                                        .TextSection>>() {
                        }
                );

                if (sections == null || sections.isEmpty()) {

                    throw new IllegalStateException(
                            "Document sections are empty."
                    );
                }

                String reconstructed = String.join(
                        "\n\n",
                        sections.stream()
                                .map(
                                        KnowledgeTextExtractionService
                                                .TextSection::content
                                )
                                .toList()
                );

                if (!reconstructed.equals(
                        input.extractedText()
                )) {

                    throw new IllegalStateException(
                            "Document source metadata mismatch."
                    );
                }

            } catch (Exception exception) {

                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Unable to restore document "
                                + "source metadata."
                );
            }
        }

        return new KnowledgeTextExtractionService
                .ExtractedDocument(
                input.extractedText(),
                sections,
                input.extractedText().length()
        );
    }
}
