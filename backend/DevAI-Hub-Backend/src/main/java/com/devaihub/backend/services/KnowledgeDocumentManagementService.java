
package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.knowledge.KnowledgeChunkInspectionResponse;
import com.devaihub.backend.dto.ai.knowledge.KnowledgeChunkPageResponse;

import com.devaihub.backend.entity.KnowledgeChunk;
import com.devaihub.backend.entity.KnowledgeDocument;
import com.devaihub.backend.entity.KnowledgeDocumentStatus;
import com.devaihub.backend.entity.ProjectMember;
import com.devaihub.backend.entity.User;

import com.devaihub.backend.repository.KnowledgeChunkRepository;
import com.devaihub.backend.repository.KnowledgeDocumentRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class KnowledgeDocumentManagementService {

    private final KnowledgeDocumentRepository documentRepository;

    private final KnowledgeChunkRepository chunkRepository;

    private final AIProjectContextService contextService;

    private final ProjectAuthorizationService authorizationService;

    private final UserRepository userRepository;

    private final KnowledgeIndexOperationRegistry operationRegistry;

    @Value("${knowledge.indexing.recovery-timeout-minutes:30}")
    private long recoveryTimeoutMinutes;

    public KnowledgeDocumentManagementService(
            KnowledgeDocumentRepository documentRepository,
            KnowledgeChunkRepository chunkRepository,
            AIProjectContextService contextService,
            ProjectAuthorizationService authorizationService,
            UserRepository userRepository,
            KnowledgeIndexOperationRegistry operationRegistry
    ) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.contextService = contextService;
        this.authorizationService = authorizationService;
        this.userRepository = userRepository;
        this.operationRegistry = operationRegistry;
    }

    // ==========================================
    // CHUNK INSPECTION
    // ==========================================

    @Transactional(readOnly = true)
    public KnowledgeChunkPageResponse getChunks(
            Long projectId,
            Long documentId,
            int page,
            int size
    ) {

        contextService.getProjectContext(projectId);

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters."
            );
        }

        KnowledgeDocument document =
                documentRepository
                        .findByIdAndProject_Id(
                                documentId,
                                projectId
                        )
                        .orElseThrow(this::documentNotFound);

        if (document.getIndexingStatus()
                != KnowledgeDocumentStatus.INDEXED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Document is not currently indexed."
            );
        }

        Page<KnowledgeChunk> result =
                chunkRepository
                        .findByDocument_IdAndDocument_Project_IdOrderByChunkIndexAsc(
                                documentId,
                                projectId,
                                PageRequest.of(page, size)
                        );

        List<KnowledgeChunkInspectionResponse> chunks =
                result.getContent()
                        .stream()
                        .map(this::toChunkResponse)
                        .toList();

        return new KnowledgeChunkPageResponse(
                projectId,
                documentId,
                document.getFileName(),
                page,
                size,
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext(),
                chunks
        );
    }

    // ==========================================
    // DOCUMENT DELETION
    // ==========================================

    @Transactional
    public void deleteDocument(
            Long projectId,
            Long documentId
    ) {

        contextService.getProjectContext(projectId);

        KnowledgeDocument document =
                findLockedDocument(
                        projectId,
                        documentId
                );

        requireManagementPermission(document);

        if (document.getIndexingStatus()
                == KnowledgeDocumentStatus.PROCESSING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete a document while indexing is in progress."
            );
        }

        chunkRepository.deleteDocumentChunks(
                documentId,
                projectId
        );

        documentRepository.delete(document);

        documentRepository.flush();
    }

    // ==========================================
    // PRIVATE HELPERS
    // ==========================================


    @Transactional
    public void recoverDocument(
            Long projectId,
            Long documentId
    ) {

        contextService.getProjectContext(projectId);

        operationRegistry.acquire(
                projectId,
                documentId
        );

        // Keep the operation reserved until the database
        // transaction has committed or rolled back.
        try {

            TransactionSynchronizationManager
                    .registerSynchronization(
                            new TransactionSynchronization() {

                                @Override
                                public void afterCompletion(
                                        int status
                                ) {

                                    operationRegistry.release(
                                            projectId,
                                            documentId
                                    );
                                }
                            }
                    );

        } catch (RuntimeException exception) {

            operationRegistry.release(
                    projectId,
                    documentId
            );

            throw exception;
        }

        KnowledgeDocument document =
                findLockedDocument(
                        projectId,
                        documentId
                );

        requireManagementPermission(document);

        if (document.getIndexingStatus()
                != KnowledgeDocumentStatus.PROCESSING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only documents stuck in PROCESSING "
                            + "can be recovered."
            );
        }

        if (recoveryTimeoutMinutes < 1) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Invalid indexing recovery configuration."
            );
        }

        LocalDateTime cutoff =
                LocalDateTime.now()
                        .minusMinutes(recoveryTimeoutMinutes);

        if (document.getUpdatedAt() == null
                || document.getUpdatedAt().isAfter(cutoff)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Document has not exceeded the "
                            + "indexing recovery timeout."
            );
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
                "Interrupted indexing operation recovered. "
                        + "Please retry indexing."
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
                .findForIndexing(
                        documentId,
                        projectId
                )
                .orElseThrow(this::documentNotFound);
    }

    private void requireManagementPermission(
            KnowledgeDocument document
    ) {

        User user = getCurrentUser();

        boolean allowed =
                authorizationService.hasRole(
                        document.getProject(),
                        user,
                        ProjectMember.MemberRole.PROJECT_MANAGER
                );

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only project managers can manage knowledge documents."
            );
        }
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required."
            );
        }

        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Authenticated user not found."
                        )
                );
    }

    private ResponseStatusException documentNotFound() {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Knowledge document not found."
        );
    }

    private KnowledgeChunkInspectionResponse toChunkResponse(
            KnowledgeChunk chunk
    ) {

        return new KnowledgeChunkInspectionResponse(
                chunk.getId(),
                chunk.getChunkIndex(),
                chunk.getContent(),
                chunk.getCharacterCount(),
                chunk.getStartOffset(),
                chunk.getEndOffset(),
                chunk.getPageNumber(),
                chunk.getEmbeddingDimensions(),
                chunk.getCreatedAt()
        );
    }
}
