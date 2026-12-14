package com.devaihub.backend.dto.ai.knowledge;

public record KnowledgeSourceResponse(

        String sourceId,

        Long documentId,
        String fileName,

        Long chunkId,
        int chunkIndex,
        Integer pageNumber,

        String excerpt,

        double semanticScore,
        double keywordScore,
        double relevanceScore

) {
}