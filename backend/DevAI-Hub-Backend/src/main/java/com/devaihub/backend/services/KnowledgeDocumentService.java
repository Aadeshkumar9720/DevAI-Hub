
package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.knowledge
        .KnowledgeDocumentResponse;

import com.devaihub.backend.entity.KnowledgeDocument;
import com.devaihub.backend.entity.KnowledgeDocumentStatus;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;

import com.devaihub.backend.repository
        .KnowledgeDocumentRepository;

import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class KnowledgeDocumentService {

    private static final int MAX_DOCUMENTS_PER_PROJECT = 50;

    private final KnowledgeDocumentRepository documentRepository;

    private final ProjectRepository projectRepository;

    private final UserRepository userRepository;

    private final AIProjectContextService contextService;

    private final KnowledgeFileValidationService validationService;

    private final KnowledgeTextExtractionService extractionService;

    private final KnowledgeChunkingService chunkingService;

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    public KnowledgeDocumentService(
            KnowledgeDocumentRepository documentRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            AIProjectContextService contextService,
            KnowledgeFileValidationService validationService,
            KnowledgeTextExtractionService extractionService,
            KnowledgeChunkingService chunkingService
    ) {

        this.documentRepository = documentRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.contextService = contextService;
        this.validationService = validationService;
        this.extractionService = extractionService;
        this.chunkingService = chunkingService;
    }

    @Transactional
    public KnowledgeDocumentResponse uploadDocument(
            Long projectId,
            MultipartFile file
    ) {

        contextService.getProjectContext(projectId);

        Project project = projectRepository
                .findForKnowledgeUpload(projectId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Project not found."
                        )
                );

        User currentUser = getCurrentUser();

        KnowledgeFileValidationService.ValidatedFile
                validatedFile = validationService.validate(file);

        if (documentRepository
                .existsByProject_IdAndChecksum(
                        projectId,
                        validatedFile.checksum()
                )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This document already exists "
                            + "in the project knowledge base."
            );
        }

        if (documentRepository.countByProject_Id(projectId)
                >= MAX_DOCUMENTS_PER_PROJECT) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A project cannot contain more "
                            + "than 50 knowledge documents."
            );
        }

        KnowledgeTextExtractionService.ExtractedDocument
                extractedDocument =
                extractionService.extract(validatedFile);

        List<KnowledgeChunkingService.TextChunk> chunks =
                chunkingService.createChunks(extractedDocument);

        KnowledgeDocument document =
                new KnowledgeDocument();

        document.setProject(project);
        document.setUploadedBy(currentUser);

        document.setFileName(
                validatedFile.fileName()
        );

        document.setFileExtension(
                validatedFile.extension()
        );

        document.setContentType(
                validatedFile.contentType()
        );

        document.setFileSize(
                validatedFile.fileSize()
        );

        document.setChecksum(
                validatedFile.checksum()
        );

        document.setExtractedText(
                extractedDocument.fullText()
        );

        try {

            document.setSourceSectionsJson(
                    objectMapper.writeValueAsString(
                            extractedDocument.sections()
                    )
            );

        } catch (Exception exception) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to preserve document source metadata."
            );
        }

        document.setCharacterCount(
                extractedDocument.characterCount()
        );

        // Actual indexed chunks will be saved later.
        document.setChunkCount(0);

        document.setIndexingStatus(
                KnowledgeDocumentStatus.PENDING
        );

        try {

            document = documentRepository
                    .saveAndFlush(document);

        } catch (DataIntegrityViolationException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Document could not be saved "
                            + "because of a data conflict."
            );
        }

        return toResponse(document);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocumentResponse> getDocuments(
            Long projectId
    ) {

        contextService.getProjectContext(projectId);

        return documentRepository
                .findByProject_IdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public KnowledgeDocumentResponse getDocument(
            Long projectId,
            Long documentId
    ) {

        contextService.getProjectContext(projectId);

        KnowledgeDocument document =
                documentRepository
                        .findByIdAndProject_Id(
                                documentId,
                                projectId
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Knowledge document not found."
                                )
                        );

        return toResponse(document);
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

    private KnowledgeDocumentResponse toResponse(
            KnowledgeDocument document
    ) {

        return new KnowledgeDocumentResponse(
                document.getId(),
                document.getProject().getId(),
                document.getUploadedBy().getId(),
                document.getUploadedBy().getName(),

                document.getFileName(),
                document.getContentType(),
                document.getFileExtension(),
                document.getFileSize(),

                document.getCharacterCount(),
                document.getChunkCount(),

                document.getIndexingStatus(),
                document.getEmbeddingModel(),
                document.getEmbeddingDimensions(),
                document.getFailureReason(),

                document.getCreatedAt(),
                document.getUpdatedAt(),
                document.getIndexedAt()
        );
    }
}
