package com.devaihub.backend.dto.ai.knowledge;

import com.devaihub.backend.entity.KnowledgeDocumentStatus;
import java.time.LocalDateTime;

public record KnowledgeDocumentResponse(

        Long id,
        Long projectId,
        Long uploadedById,
        String uploadedByName,

        String fileName,
        String contentType,
        String fileExtension,
        Long fileSize,

        int characterCount,
        int chunkCount,

        KnowledgeDocumentStatus indexingStatus,
        String embeddingModel,
        Integer embeddingDimensions,
        String failureReason,

        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime indexedAt

) {
}