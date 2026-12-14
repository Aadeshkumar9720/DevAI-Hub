
package com.devaihub.backend.dto.ai.knowledge;

import java.time.LocalDateTime;

public record KnowledgeChunkInspectionResponse(

        Long chunkId,
        int chunkIndex,
        String content,
        int characterCount,
        int startOffset,
        int endOffset,
        Integer pageNumber,
        int embeddingDimensions,
        LocalDateTime createdAt

) {
}
