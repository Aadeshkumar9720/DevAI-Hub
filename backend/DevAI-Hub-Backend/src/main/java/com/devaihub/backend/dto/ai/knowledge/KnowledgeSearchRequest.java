package com.devaihub.backend.dto.ai.knowledge;

import jakarta.validation.constraints.*;

public record KnowledgeSearchRequest(

        @NotBlank(message = "Search query is required.")
        @Size(max = 3000)
        String query,

        @Min(1)
        @Max(20)
        Integer topK,

        @DecimalMin("0.0")
        @DecimalMax("1.0")
        Double minimumScore

) {

    public String normalizedQuery() {
        return query == null ? "" : query.trim();
    }

    public int resolvedTopK() {
        return topK == null ? 5 : topK;
    }

    public double resolvedMinimumScore() {
        return minimumScore == null ? 0.30 : minimumScore;
    }
}