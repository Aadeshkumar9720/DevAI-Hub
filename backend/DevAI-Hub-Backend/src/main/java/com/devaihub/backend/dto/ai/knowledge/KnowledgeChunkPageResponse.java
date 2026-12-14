
package com.devaihub.backend.dto.ai.knowledge;

import java.util.List;

public record KnowledgeChunkPageResponse(

        Long projectId,
        Long documentId,
        String fileName,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        List<KnowledgeChunkInspectionResponse> chunks

) {
}
