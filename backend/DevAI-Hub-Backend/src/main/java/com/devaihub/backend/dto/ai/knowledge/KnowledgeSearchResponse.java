package com.devaihub.backend.dto.ai.knowledge;

import java.util.List;

public record KnowledgeSearchResponse(

        Long projectId,
        String query,

        int totalCandidates,
        int returnedResults,

        List<KnowledgeSourceResponse> results

) {
}