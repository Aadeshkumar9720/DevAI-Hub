package com.devaihub.backend.dto.ai.knowledge;

import java.time.LocalDateTime;
import java.util.List;

public record KnowledgeAnswerResponse(

        Long projectId,

        String question,
        String answer,

        boolean sufficientContext,

        int retrievedChunks,

        List<KnowledgeSourceResponse> sources,
        List<String> limitations,

        LocalDateTime generatedAt

) {
}