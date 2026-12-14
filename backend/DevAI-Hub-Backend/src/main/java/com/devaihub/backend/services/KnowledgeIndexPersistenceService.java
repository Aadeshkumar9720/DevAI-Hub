
package com.devaihub.backend.services;

import com.devaihub.backend.entity.KnowledgeDocument;
import com.devaihub.backend.entity.KnowledgeDocumentStatus;
import com.devaihub.backend.entity.KnowledgeChunk;

import com.devaihub.backend.repository
        .KnowledgeDocumentRepository;

import com.devaihub.backend.repository
        .KnowledgeChunkRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class KnowledgeIndexPersistenceService {

    private final KnowledgeDocumentRepository
            documentRepository;

    private final KnowledgeChunkRepository
            chunkRepository;

    private final KnowledgeEmbeddingService
            embeddingService;

    public KnowledgeIndexPersistenceService(
            KnowledgeDocumentRepository documentRepository,
            KnowledgeChunkRepository chunkRepository,
            KnowledgeEmbeddingService embeddingService
    ) {

        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.embeddingService = embeddingService;
    }

    public record IndexingInput(
            Long documentId,
            String extractedText,
            String sourceSectionsJson,
            Long version
    ) {
    }

    @Transactional
    public IndexingInput beginIndexing(
            Long projectId,
            Long documentId
    ) {

        KnowledgeDocument document =
                findLockedDocument(projectId, documentId);

        if (document.getIndexingStatus()
                == KnowledgeDocumentStatus.PROCESSING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Document indexing is already in progress."
            );
        }

        if (document.getExtractedText() == null
                || document.getExtractedText().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document has no extracted text."
            );
        }

        document.setIndexingStatus(
                KnowledgeDocumentStatus.PROCESSING
        );

        document.setFailureReason(null);

        documentRepository.saveAndFlush(document);

        return new IndexingInput(
                document.getId(),
                document.getExtractedText(),
                document.getSourceSectionsJson(),
                document.getVersion()
        );
    }

    @Transactional
    public void completeIndexing(
            Long projectId,
            Long documentId,
            Long expectedVersion,
            List<KnowledgeChunkingService.TextChunk> chunks,
            List<double[]> embeddings
    ) {

        KnowledgeDocument document =
                findLockedDocument(projectId, documentId);

        verifyIndexingVersion(document, expectedVersion);

        if (chunks.isEmpty()
                || chunks.size() != embeddings.size()) {

            throw new IllegalStateException(
                    "Chunk and embedding counts do not match."
            );
        }

        chunkRepository.deleteDocumentChunks(
                documentId,
                projectId
        );

        List<KnowledgeChunk> entities =
                new ArrayList<>();

        for (int index = 0;
             index < chunks.size();
             index++) {

            KnowledgeChunkingService.TextChunk source =
                    chunks.get(index);

            double[] vector = embeddings.get(index);

            if (vector.length
                    != embeddingService.getDimensions()) {

                throw new IllegalStateException(
                        "Invalid embedding dimensions."
                );
            }

            KnowledgeChunk chunk =
                    new KnowledgeChunk();

            chunk.setDocument(document);

            chunk.setChunkIndex(
                    source.chunkIndex()
            );

            chunk.setContent(
                    source.content()
            );

            chunk.setCharacterCount(
                    source.characterCount()
            );

            chunk.setStartOffset(
                    source.startOffset()
            );

            chunk.setEndOffset(
                    source.endOffset()
            );

            chunk.setPageNumber(
                    source.pageNumber()
            );

            chunk.setEmbeddingJson(
                    embeddingService.serializeEmbedding(
                            vector
                    )
            );

            chunk.setEmbeddingDimensions(
                    vector.length
            );

            entities.add(chunk);
        }

        chunkRepository.saveAllAndFlush(entities);

        document.setChunkCount(entities.size());

        document.setEmbeddingModel(
                embeddingService.getModel()
        );

        document.setEmbeddingDimensions(
                embeddingService.getDimensions()
        );

        document.setIndexedAt(LocalDateTime.now());

        document.setFailureReason(null);

        document.setIndexingStatus(
                KnowledgeDocumentStatus.INDEXED
        );

        documentRepository.saveAndFlush(document);
    }

    @Transactional
    public void markFailed(
            Long projectId,
            Long documentId,
            Long expectedVersion,
            String reason
    ) {

        KnowledgeDocument document =
                findLockedDocument(projectId, documentId);

        if (document.getIndexingStatus()
                != KnowledgeDocumentStatus.PROCESSING
                || !Objects.equals(
                document.getVersion(),
                expectedVersion
        )) {

            return;
        }

        chunkRepository.deleteDocumentChunks(
                documentId,
                projectId
        );

        document.setChunkCount(0);
        document.setEmbeddingModel(null);
        document.setEmbeddingDimensions(null);
        document.setIndexedAt(null);

        document.setFailureReason(
                reason == null
                        ? "Document indexing failed."
                        : reason
        );

        document.setIndexingStatus(
                KnowledgeDocumentStatus.FAILED
        );

        documentRepository.saveAndFlush(document);
    }

    private KnowledgeDocument findLockedDocument(
            Long projectId,
            Long documentId
    ) {

        return documentRepository
                .findForIndexing(documentId, projectId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Knowledge document not found."
                        )
                );
    }

    private void verifyIndexingVersion(
            KnowledgeDocument document,
            Long expectedVersion
    ) {

        if (document.getIndexingStatus()
                != KnowledgeDocumentStatus.PROCESSING
                || !Objects.equals(
                document.getVersion(),
                expectedVersion
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Document indexing state has changed."
            );
        }
    }
}
