package com.devaihub.backend.dto.ai.knowledge;

public record KnowledgeChunkResponse(

        Long id,
        Long documentId,
        int chunkIndex,

        String content,
        int characterCount,

        int startOffset,
        int endOffset,
        Integer pageNumber

) {
}